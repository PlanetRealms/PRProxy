package com.planetrealms.proxy.server.listener;

import com.planetrealms.protocol.annotation.PRNotificationListener;
import com.planetrealms.protocol.communication.NotificationHandler;

import com.planetrealms.protocol.communication.server.ServerPingResponseNotification;
import com.planetrealms.proxy.server.downstream.GameServerPingManager;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRNotificationListener(ServerPingResponseNotification.class)
public class ServerPingResponseHandler implements NotificationHandler<ServerPingResponseNotification> {
    private final GameServerPingManager gameServerPingManager = INSTANCE.getGameServerPingManager();

    @Override
    public void handle(@NotNull ServerPingResponseNotification event) {
        this.gameServerPingManager.onResponse(event.getOriginInstanceId());
    }
}
