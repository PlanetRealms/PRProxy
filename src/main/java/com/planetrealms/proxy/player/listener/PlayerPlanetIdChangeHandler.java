package com.planetrealms.proxy.player.listener;

import com.planetrealms.protocol.annotation.PRNotificationListener;
import com.planetrealms.protocol.communication.NotificationHandler;

import com.planetrealms.protocol.communication.player.PlayerPlanetIdChangedNotification;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRNotificationListener(PlayerPlanetIdChangedNotification.class)
public class PlayerPlanetIdChangeHandler implements NotificationHandler<PlayerPlanetIdChangedNotification> {
    private final PRProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void handle(@NotNull PlayerPlanetIdChangedNotification event) {
        this.playerManager.setPlayerPlanetId(event.getPlayerId(), event.getNewPlanetId());
    }
}
