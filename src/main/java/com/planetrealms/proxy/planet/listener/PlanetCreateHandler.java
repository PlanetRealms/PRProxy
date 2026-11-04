package com.planetrealms.proxy.planet.listener;

import com.planetrealms.protocol.annotation.PRNotificationListener;
import com.planetrealms.protocol.communication.NotificationHandler;

import com.planetrealms.protocol.communication.planet.PlanetCreatedNotification;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRNotificationListener(PlanetCreatedNotification.class)
public class PlanetCreateHandler implements NotificationHandler<PlanetCreatedNotification> {

    @Override
    public void handle(@NotNull PlanetCreatedNotification event) {
        // Since a planet is created with the player ID, this should be safe.
        INSTANCE.getProxyPlayerManager().setPlayerPlanetId(event.getPlanetId(), event.getPlanetId());
    }
}
