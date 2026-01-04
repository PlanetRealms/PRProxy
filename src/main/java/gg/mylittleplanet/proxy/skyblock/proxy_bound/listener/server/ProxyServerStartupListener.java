package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener.server;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.server.ProxyServerStartupEvent;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(ProxyServerStartupEvent.class)
public class ProxyServerStartupListener implements EventSubscriber<ProxyServerStartupEvent> {

    @Override
    public void onEvent(@NotNull ProxyServerStartupEvent event) {
        INSTANCE.getProxyServerManager().add(event.getOriginServerId(), event.getServerData());
    }
}
