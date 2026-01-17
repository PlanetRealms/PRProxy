package gg.mylittleplanet.proxy.planet.listener;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.planet.UpstreamPlanetLoadEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamPlanetLoadEvent.class)
public class UpstreamPlanetLoadListener implements ProtocolEventSubscriber<UpstreamPlanetLoadEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamPlanetLoadEvent event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginServerId(), event.getPlanetData());
    }
}
