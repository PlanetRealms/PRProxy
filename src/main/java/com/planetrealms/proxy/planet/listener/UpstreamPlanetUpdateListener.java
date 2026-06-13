package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.planet.UpstreamPlanetUpdateEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlanetUpdateEvent.class)
public class UpstreamPlanetUpdateListener implements ProtocolEventSubscriber<UpstreamPlanetUpdateEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamPlanetUpdateEvent event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginServerId(), event.getPlanetData());
    }
}
