package com.planetrealms.proxy.player.connection.listener;

import com.planetrealms.protocol.annotation.PRRequestListener;
import com.planetrealms.protocol.communication.RequestHandler;

import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.proxy.player.connection.PlayerConnectionRouter;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.proxy.server.downstream.GameServerType;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;

import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.communication.player.connection.PlayerRedirectRequest;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRequestListener(PlayerRedirectRequest.class)
public class PlayerRedirectRequestHandler implements RequestHandler<PlayerRedirectRequest, String> {
    private final ProxyServer proxy = INSTANCE.getServer();
    private final PlayerConnectionRouter playerConnectionRouter = INSTANCE.getPlayerConnectionRouter();
    private final PRProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public @NotNull CompletableFuture<String> handle(@NotNull PlayerRedirectRequest event) {
        final UUID playerId = event.getPlayerId();
        final GameServerType serverType = GameServerType.fromProtocol(event.getServerRedirectType());
        final PRProxyPlayer proxyPlayer = this.playerManager.getFromCache(playerId);

        final Player player = this.proxy.getPlayer(playerId).orElse(null);
        if (player == null || proxyPlayer == null) {
            DEBUG_LOGGER.warn(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player not found in the proxy when trying to redirect. Possibly disconnected?"
            );
            return CompletableFuture.completedFuture(null);
        }

        final GameServer bestServer = this.playerConnectionRouter.chooseServer(proxyPlayer, serverType);
        if (bestServer == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Unable to find a " + serverType + " server to redirect " + playerId + " to"
            );
            return CompletableFuture.completedFuture(null);
        }

        final String serverId = bestServer.getServerId();

        final Optional<RegisteredServer> optBestServer = bestServer.getRegisteredServer();
        if (optBestServer.isEmpty()) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Game server " + serverId + " is not running in the proxy when trying to redirect player " + playerId
            );
            return CompletableFuture.completedFuture(null);
        }
        
        if (!event.isSendToServer())
            return CompletableFuture.completedFuture(serverId);

        return player.createConnectionRequest(optBestServer.get()).connect()
                .handle((result, error) -> {
                    if (error != null) {
                        DEBUG_LOGGER.error(
                                DebugSourceImpl.PLAYER_CONNECTION,
                                "Exception occurred while redirecting player " + playerId + " to " + serverId,
                                error
                        );
                        return null;
                    }
                    if (!result.isSuccessful()) {
                        DEBUG_LOGGER.error(
                                DebugSourceImpl.PLAYER_CONNECTION,
                                "Failed to redirect player " + playerId + " to " + serverId
                                        + ". Reason: " + result.getReasonComponent()
                                        .map(ColorUtils::stripColor).orElse("none")
                        );
                        return null;
                    }
                    DEBUG_LOGGER.debug(
                            DebugSourceImpl.PLAYER_CONNECTION,
                            "Redirected player " + playerId + " to server " + serverId
                    );
                    return serverId;
                });
    }
}
