package com.planetrealms.proxy.player.listener;

import com.planetrealms.protocol.communication.player.PlayerPlanetIdChangedNotification;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class PlayerPlanetIdChangeHandler  {
    private final PRProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    public void handle(@NotNull PlayerPlanetIdChangedNotification event) {
        this.playerManager.setPlayerPlanetId(event.getPlayerId(), event.getNewPlanetId());
    }
}
