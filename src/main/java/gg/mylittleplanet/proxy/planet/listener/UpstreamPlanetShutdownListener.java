package gg.mylittleplanet.proxy.planet.listener;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.planet.UpstreamPlanetShutdownEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamPlanetShutdownEvent.class)
public class UpstreamPlanetShutdownListener implements ProtocolEventSubscriber<UpstreamPlanetShutdownEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamPlanetShutdownEvent event)  {
        INSTANCE.getProxyPlanetManager().removeByPlanetId(event.getOriginServerId(), event.getPlanetId());
    }
}
