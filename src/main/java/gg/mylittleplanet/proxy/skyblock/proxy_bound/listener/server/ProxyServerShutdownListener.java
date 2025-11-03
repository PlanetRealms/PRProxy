package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener.server;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.server.ProxyServerShutdownEvent;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(ProxyServerShutdownEvent.class)
public class ProxyServerShutdownListener implements EventSubscriber<ProxyServerShutdownEvent> {

    @Override
    public void onEvent(@NotNull ProxyServerShutdownEvent event) {
        final String serverId = event.getInstanceId();

        INSTANCE.getProxyServerManager().remove(serverId);
        INSTANCE.getProxyPlanetManager().remove(serverId);

        INSTANCE.getRedirectedPlayerManager().addAll(event.getPlayers());
    }
}
