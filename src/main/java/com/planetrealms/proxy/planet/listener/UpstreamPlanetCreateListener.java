package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.planet.UpstreamPlanetCreateEvent;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlanetCreateEvent.class)
public class UpstreamPlanetCreateListener implements ProtocolEventSubscriber<UpstreamPlanetCreateEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamPlanetCreateEvent event) {
        // Since a planet is created with the player ID, this should be safe.
        INSTANCE.getProxyPlayerManager().setPlayerPlanetId(event.getPlanetId(), event.getPlanetId());
    }
}
