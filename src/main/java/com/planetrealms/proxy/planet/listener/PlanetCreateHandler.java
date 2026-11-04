package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.communication.planet.PlanetCreatedNotification;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class PlanetCreateHandler  {

    public void handle(@NotNull PlanetCreatedNotification event) {
        // Since a planet is created with the player ID, this should be safe.
        INSTANCE.getProxyPlayerManager().setPlayerPlanetId(event.getPlanetId(), event.getPlanetId());
    }
}
