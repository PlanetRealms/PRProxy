package com.planetrealms.proxy.player.listener.upstream;

import com.planetrealms.proxy.server.BackendServerType;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.player.connection.UpstreamPlayerRedirectRequestEvent;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import com.planetrealms.proxy.server.BackendServerManager;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlayerRedirectRequestEvent.class)
public class UpstreamPlayerRedirectRequestListener implements ProtocolRPCEventSubscriber<UpstreamPlayerRedirectRequestEvent> {
    private final ProxyServer proxy = INSTANCE.getServer();
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();
    private final PRProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamPlayerRedirectRequestEvent event) {
        final UUID playerId = event.getPlayerId();
        final ProtocolServerType serverType = event.getServerRedirectType();
        final PRProxyPlayer proxyPlayer = this.playerManager.getFromCache(playerId);

        final Player player = this.proxy.getPlayer(playerId).orElse(null);
        if (player == null) {
            DEBUG_LOGGER.warn(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player not found in the proxy when trying to redirect. Possibly disconnected?"
            );
            return CompletableFuture.completedFuture(RPCResponse.forEvent(event, null));
        }

        final RegisteredServer bestServer = this.backendServerManager.findBestServer(proxyPlayer, BackendServerType.getServerType(serverType)).orElse(null);
        if (bestServer == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Unable to find a " + serverType + " server to redirect " + playerId + " to"
            );
            return CompletableFuture.completedFuture(RPCResponse.forEvent(event, null));
        }

        if (event.isSendToServer())
            player.createConnectionRequest(bestServer).fireAndForget();

        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, bestServer.getServerInfo().getName()));
    }
}
