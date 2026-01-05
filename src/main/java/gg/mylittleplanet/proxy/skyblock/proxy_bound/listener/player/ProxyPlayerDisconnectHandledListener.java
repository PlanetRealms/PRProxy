package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener.player;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.skyblock.player.MLPProxyPlayerManager;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.player.ProxyPlayerDisconnectHandledEvent;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(ProxyPlayerDisconnectHandledEvent.class)
public class ProxyPlayerDisconnectHandledListener implements EventSubscriber<ProxyPlayerDisconnectHandledEvent> {
    private final MLPProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void onEvent(@NotNull ProxyPlayerDisconnectHandledEvent event) {
        if (INSTANCE.getProxy().isShuttingDown()) return;

        this.playerManager.handleDisconnectEvent(event);
    }
}
