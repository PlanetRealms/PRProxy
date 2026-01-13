package gg.mylittleplanet.proxy.planet.listener;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.protocol.event.planet.UpstreamPlanetShutdownEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamPlanetShutdownEvent.class)
public class UpstreamPlanetShutdownListener implements EventSubscriber<UpstreamPlanetShutdownEvent> {

    @Override
    public void onEvent(@NotNull UpstreamPlanetShutdownEvent event)  {
        INSTANCE.getProxyPlanetManager().removeByPlanetId(event.getOriginServerId(), event.getPlanetId());
    }
}
