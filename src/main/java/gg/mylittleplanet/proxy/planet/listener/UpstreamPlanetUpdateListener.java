package gg.mylittleplanet.proxy.planet.listener;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.protocol.event.planet.UpstreamPlanetUpdateEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamPlanetUpdateEvent.class)
public class UpstreamPlanetUpdateListener implements EventSubscriber<UpstreamPlanetUpdateEvent> {

    @Override
    public void onEvent(@NotNull UpstreamPlanetUpdateEvent event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginServerId(), event.getPlanetData());
    }
}
