package gg.mylittleplanet.proxy.player.listener;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.protocol.event.player.connection.UpstreamPlayerDisconnectHandledEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamPlayerDisconnectHandledEvent.class)
public class UpstreamPlayerDisconnectHandledListener implements EventSubscriber<UpstreamPlayerDisconnectHandledEvent> {
    private final MLPProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void onEvent(@NotNull UpstreamPlayerDisconnectHandledEvent event) {
        if (INSTANCE.getProxy().isShuttingDown()) return;

        this.playerManager.handleDisconnectEvent(event);
    }
}
