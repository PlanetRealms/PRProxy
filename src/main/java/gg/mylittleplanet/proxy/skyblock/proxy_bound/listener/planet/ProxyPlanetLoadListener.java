package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener.planet;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.planet.ProxyPlanetLoadEvent;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(ProxyPlanetLoadEvent.class)
public class ProxyPlanetLoadListener implements EventSubscriber<ProxyPlanetLoadEvent> {

    @Override
    public void onEvent(@NotNull ProxyPlanetLoadEvent event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginServerId(), event.getPlanetData());
    }
}
