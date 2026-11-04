package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.communication.planet.PlanetLoadedNotification;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class PlanetLoadHandler  {

    public void handle(@NotNull PlanetLoadedNotification event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginInstanceId(), event.getPlanetData());
    }
}
