package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.planet.UpstreamPlanetShutdownEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlanetShutdownEvent.class)
public class UpstreamPlanetShutdownListener implements ProtocolEventSubscriber<UpstreamPlanetShutdownEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamPlanetShutdownEvent event)  {
        INSTANCE.getProxyPlanetManager().removeByPlanetId(event.getOriginServerId(), event.getPlanetId());
    }
}
