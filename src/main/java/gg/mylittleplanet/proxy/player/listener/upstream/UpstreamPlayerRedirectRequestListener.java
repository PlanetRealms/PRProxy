package gg.mylittleplanet.proxy.player.listener.upstream;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;

import gg.mylittleplanet.event.impl.rabbitmq.rpc.RPCResponse;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.protocol.annotation.MLPRemoteListener;
import gg.mylittleplanet.protocol.event.ProtocolRPCEventSubscriber;
import gg.mylittleplanet.protocol.event.player.connection.UpstreamPlayerRedirectRequestEvent;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import gg.mylittleplanet.proxy.player.MLPProxyPlayer;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import gg.mylittleplanet.proxy.server.BackendServerManager;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;
import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPRemoteListener(UpstreamPlayerRedirectRequestEvent.class)
public class UpstreamPlayerRedirectRequestListener implements ProtocolRPCEventSubscriber<UpstreamPlayerRedirectRequestEvent> {
    private final ProxyServer proxy = INSTANCE.getProxy();
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();
    private final MLPProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamPlayerRedirectRequestEvent event) {
        final UUID playerId = event.getPlayerId();
        final ProtocolServerType serverType = event.getServerRedirectType();
        final MLPProxyPlayer proxyPlayer = this.playerManager.getFromCache(playerId);

        final Player player = this.proxy.getPlayer(playerId).orElse(null);
        if (player == null) {
            DEBUG_LOGGER.warn(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player not found in the proxy when trying to redirect. Possibly disconnected?"
            );
            return CompletableFuture.completedFuture(RPCResponse.forEvent(event, null));
        }

        final RegisteredServer bestServer = this.backendServerManager.findBestServer(proxyPlayer, serverType).orElse(null);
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
