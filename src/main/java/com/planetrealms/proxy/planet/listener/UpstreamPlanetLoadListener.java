package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.planet.UpstreamPlanetLoadEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlanetLoadEvent.class)
public class UpstreamPlanetLoadListener implements ProtocolEventSubscriber<UpstreamPlanetLoadEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamPlanetLoadEvent event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginServerId(), event.getPlanetData());
    }
}
