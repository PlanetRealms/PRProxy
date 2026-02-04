package gg.mylittleplanet.proxy.player.listener.upstream;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.player.connection.UpstreamPlayerDisconnectHandledEvent;
import gg.mylittleplanet.protocol.annotation.MLPRemoteListener;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPRemoteListener(UpstreamPlayerDisconnectHandledEvent.class)
public class UpstreamPlayerDisconnectHandledListener implements ProtocolEventSubscriber<UpstreamPlayerDisconnectHandledEvent> {
    private final MLPProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerDisconnectHandledEvent event) {
        if (INSTANCE.getProxy().isShuttingDown()) return;

        this.playerManager.handleDisconnectEvent(event);
    }
}
