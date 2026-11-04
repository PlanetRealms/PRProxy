package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.annotation.PRNotificationListener;
import com.planetrealms.protocol.communication.NotificationHandler;

import com.planetrealms.protocol.communication.planet.PlanetUpdatedNotification;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRNotificationListener(PlanetUpdatedNotification.class)
public class PlanetUpdateHandler implements NotificationHandler<PlanetUpdatedNotification> {

    @Override
    public void handle(@NotNull PlanetUpdatedNotification event) {
        INSTANCE.getProxyPlanetManager().add(event.getOriginInstanceId(), event.getPlanetData());
    }
}
