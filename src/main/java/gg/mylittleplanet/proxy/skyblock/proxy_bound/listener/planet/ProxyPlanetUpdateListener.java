package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener.planet;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.planet.ProxyPlanetUpdateEvent;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(ProxyPlanetUpdateEvent.class)
public class ProxyPlanetUpdateListener implements EventSubscriber<ProxyPlanetUpdateEvent> {

    @Override
    public void onEvent(@NotNull ProxyPlanetUpdateEvent event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginServerId(), event.getPlanetData());
    }
}
