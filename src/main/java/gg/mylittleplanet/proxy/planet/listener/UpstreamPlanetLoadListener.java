package gg.mylittleplanet.proxy.planet.listener;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.protocol.event.planet.UpstreamPlanetLoadEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamPlanetLoadEvent.class)
public class UpstreamPlanetLoadListener implements EventSubscriber<UpstreamPlanetLoadEvent> {

    @Override
    public void onEvent(@NotNull UpstreamPlanetLoadEvent event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginServerId(), event.getPlanetData());
    }
}
