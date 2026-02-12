package gg.mylittleplanet.proxy.player.listener.upstream;

import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.protocol.annotation.MLPRemoteListener;
import gg.mylittleplanet.protocol.event.ProtocolEventBus;
import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.player.connection.DownstreamPlayerRedirectResponseEvent;
import gg.mylittleplanet.protocol.event.player.connection.UpstreamPlayerRedirectRequestEvent;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import gg.mylittleplanet.proxy.ProtocolEventBusType;
import gg.mylittleplanet.proxy.player.MLPProxyPlayer;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import gg.mylittleplanet.proxy.server.BackendServerManager;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPRemoteListener(UpstreamPlayerRedirectRequestEvent.class)
public class UpstreamPlayerRedirectRequestListener implements ProtocolEventSubscriber<UpstreamPlayerRedirectRequestEvent> {
    private final ProxyServer proxy = INSTANCE.getProxy();
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();
    private final MLPProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerRedirectRequestEvent event) {
        final UUID playerId = event.getPlayerId();
        final ProtocolServerType serverType = event.getServerRedirectType();
        final String instance = event.getOriginServerId();
        final ProtocolEventBus eventBus = INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK);
        final MLPProxyPlayer proxyPlayer = this.playerManager.getFromCache(playerId);

        // FIXME use RPCs here when they get merged
        this.proxy.getPlayer(playerId).ifPresent(player ->
                this.backendServerManager.findBestServer(proxyPlayer, serverType).ifPresentOrElse(server -> {
                            if (event.isSendToServer())
                                player.createConnectionRequest(server).fireAndForget();

                            eventBus.postToServer(new DownstreamPlayerRedirectResponseEvent(playerId, server.getServerInfo().getName()), instance);
                        },
                        () -> eventBus.postToServer(new DownstreamPlayerRedirectResponseEvent(playerId, null), instance))
        );
    }
}
