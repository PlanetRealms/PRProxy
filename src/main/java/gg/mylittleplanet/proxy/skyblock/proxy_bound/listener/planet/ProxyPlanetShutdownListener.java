package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener.planet;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.planet.ProxyPlanetShutdownEvent;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(ProxyPlanetShutdownEvent.class)
public class ProxyPlanetShutdownListener implements EventSubscriber<ProxyPlanetShutdownEvent> {

    @Override
    public void onEvent(@NotNull ProxyPlanetShutdownEvent event)  {
        INSTANCE.getProxyPlanetManager().removeByPlanetId(event.getOriginServerId(), event.getPlanetId());
    }
}
