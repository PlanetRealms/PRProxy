package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener.server;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.server.ProxyServerPingResponseEvent;
import gg.mylittleplanet.proxy.skyblock.server.ping.ProxyPingManager;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(ProxyServerPingResponseEvent.class)
public class ProxyServerPingResponseListener implements EventSubscriber<ProxyServerPingResponseEvent> {
    private final ProxyPingManager proxyPingManager = INSTANCE.getProxyPingManager();

    @Override
    public void onEvent(@NotNull ProxyServerPingResponseEvent event) {
        this.proxyPingManager.onResponse(event.getOriginServerId());
    }
}
