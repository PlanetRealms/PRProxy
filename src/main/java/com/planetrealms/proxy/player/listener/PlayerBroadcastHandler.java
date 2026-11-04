package com.planetrealms.proxy.player.listener;

import com.planetrealms.protocol.annotation.PRNotificationListener;
import com.planetrealms.protocol.communication.NotificationHandler;

import com.velocitypowered.api.proxy.ProxyServer;
import com.planetrealms.protocol.communication.player.PlayerBroadcastNotification;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRNotificationListener(PlayerBroadcastNotification.class)
public class PlayerBroadcastHandler implements NotificationHandler<PlayerBroadcastNotification> {
    private final ProxyServer server = INSTANCE.getServer();

    @Override
    public void handle(@NotNull PlayerBroadcastNotification event) {
        final Component component = event.getMessage();

        this.server.getAllPlayers()
                .forEach(player -> player.sendMessage(component));
    }
}
