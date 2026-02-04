package gg.mylittleplanet.proxy.planet.listener;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.planet.UpstreamPlanetUpdateEvent;
import gg.mylittleplanet.protocol.annotation.MLPRemoteListener;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPRemoteListener(UpstreamPlanetUpdateEvent.class)
public class UpstreamPlanetUpdateListener implements ProtocolEventSubscriber<UpstreamPlanetUpdateEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamPlanetUpdateEvent event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginServerId(), event.getPlanetData());
    }
}
