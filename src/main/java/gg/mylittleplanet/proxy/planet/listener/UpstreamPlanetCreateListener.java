package gg.mylittleplanet.proxy.planet.listener;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.planet.UpstreamPlanetCreateEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamPlanetCreateEvent.class)
public class UpstreamPlanetCreateListener implements ProtocolEventSubscriber<UpstreamPlanetCreateEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamPlanetCreateEvent event) {
        // Since a planet is created with the player ID, this should be safe.
        INSTANCE.getProxyPlayerManager().setPlayerPlanetId(event.getPlanetId(), event.getPlanetId());
    }
}
