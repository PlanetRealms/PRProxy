package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.annotation.PRNotificationListener;
import com.planetrealms.protocol.communication.NotificationHandler;

import com.planetrealms.protocol.communication.planet.PlanetLoadedNotification;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRNotificationListener(PlanetLoadedNotification.class)
public class PlanetLoadHandler implements NotificationHandler<PlanetLoadedNotification> {

    @Override
    public void handle(@NotNull PlanetLoadedNotification event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginInstanceId(), event.getPlanetData());
    }
}
