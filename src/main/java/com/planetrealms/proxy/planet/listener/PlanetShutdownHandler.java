package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.annotation.PRNotificationListener;
import com.planetrealms.protocol.communication.NotificationHandler;

import com.planetrealms.protocol.communication.planet.PlanetShutdownNotification;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRNotificationListener(PlanetShutdownNotification.class)
public class PlanetShutdownHandler implements NotificationHandler<PlanetShutdownNotification> {

    @Override
    public void handle(@NotNull PlanetShutdownNotification event)  {
        INSTANCE.getProxyPlanetManager().removeByPlanetId(event.getOriginInstanceId(), event.getPlanetId());
    }
}
