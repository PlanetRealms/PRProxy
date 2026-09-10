package com.planetrealms.proxy.player.connection.listener.upstream;

import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.proxy.player.connection.PlayerConnectionRouter;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.proxy.server.downstream.GameServerType;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.player.connection.UpstreamPlayerRedirectRequestEvent;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlayerRedirectRequestEvent.class)
public class UpstreamPlayerRedirectRequestListener implements ProtocolRPCEventSubscriber<UpstreamPlayerRedirectRequestEvent> {
    private final ProxyServer proxy = INSTANCE.getServer();
    private final PlayerConnectionRouter playerConnectionRouter = INSTANCE.getPlayerConnectionRouter();
    private final PRProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamPlayerRedirectRequestEvent event) {
        final UUID playerId = event.getPlayerId();
        final GameServerType serverType = GameServerType.fromProtocol(event.getServerRedirectType());
        final PRProxyPlayer proxyPlayer = this.playerManager.getFromCache(playerId);

        final Player player = this.proxy.getPlayer(playerId).orElse(null);
        if (player == null) {
            DEBUG_LOGGER.warn(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player not found in the proxy when trying to redirect. Possibly disconnected?"
            );
            return CompletableFuture.completedFuture(RPCResponse.forEvent(event, null));
        }

        final GameServer bestServer = this.playerConnectionRouter.chooseServer(proxyPlayer, serverType);
        if (bestServer == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Unable to find a " + serverType + " server to redirect " + playerId + " to"
            );
            return CompletableFuture.completedFuture(RPCResponse.forEvent(event, null));
        }

        final String serverId = bestServer.getServerId();

        final Optional<RegisteredServer> optBestServer = bestServer.getRegisteredServer();
        if (optBestServer.isEmpty()) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Game server " + serverId + " is not running in the proxy when trying to redirect player " + playerId
            );
            return CompletableFuture.completedFuture(RPCResponse.forEvent(event, null));
        }
        
        if (event.isSendToServer())
            return player.createConnectionRequest(optBestServer.get()).connect()
                    .thenAccept(result -> {
                        if (result.isSuccessful()) {
                            DEBUG_LOGGER.debug(
                                    DebugSourceImpl.PLAYER_CONNECTION,
                                    "Redirected player " + playerId + " to server " + serverId
                            );
                        } else {
                            DEBUG_LOGGER.error(
                                    DebugSourceImpl.PLAYER_CONNECTION,
                                    "Failed to redirect player " + playerId + " to server " + serverId +
                                            ". Reason: " + result.getReasonComponent()
                                            .map(ColorUtils::stripColor)
                                            .orElse("none")
                            );
                        }
                    })
                    .exceptionally(throwable -> {
                        DEBUG_LOGGER.error(
                                DebugSourceImpl.PLAYER_CONNECTION,
                                "Exception occurred while redirecting player " + playerId + " to server " + serverId,
                                throwable
                        );
                        return null;
                    })
                    .thenApply(_ -> RPCResponse.forEvent(event, bestServer.getServerId()));

        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, bestServer.getServerId()));
    }
}
