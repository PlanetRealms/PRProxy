package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.communication.planet.PlanetShutdownNotification;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class PlanetShutdownHandler  {

    public void handle(@NotNull PlanetShutdownNotification event)  {
        INSTANCE.getProxyPlanetManager().removeByPlanetId(event.getOriginInstanceId(), event.getPlanetId());
    }
}
