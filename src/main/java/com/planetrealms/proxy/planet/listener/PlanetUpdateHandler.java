package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.communication.planet.PlanetUpdatedNotification;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class PlanetUpdateHandler  {

    public void handle(@NotNull PlanetUpdatedNotification event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginInstanceId(), event.getPlanetData());
    }
}
