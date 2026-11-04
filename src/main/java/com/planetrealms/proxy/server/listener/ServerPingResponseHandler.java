package com.planetrealms.proxy.server.listener;

import com.planetrealms.protocol.communication.server.ServerPingResponseNotification;
import com.planetrealms.proxy.server.downstream.GameServerPingManager;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class ServerPingResponseHandler  {
    private final GameServerPingManager gameServerPingManager = INSTANCE.getGameServerPingManager();

    public void handle(@NotNull ServerPingResponseNotification event) {
        this.gameServerPingManager.onResponse(event.getOriginInstanceId());
    }
}
