package com.planetrealms.proxy.player.listener;

import com.planetrealms.protocol.annotation.PRNotificationListener;
import com.planetrealms.protocol.communication.NotificationHandler;

import com.velocitypowered.api.proxy.ProxyServer;
import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.protocol.communication.player.PlayerPurgeNotification;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRNotificationListener(PlayerPurgeNotification.class)
public class PlayerPurgeHandler implements NotificationHandler<PlayerPurgeNotification> {
    private final ProxyServer server = INSTANCE.getServer();
    private final PRProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void handle(@NotNull PlayerPurgeNotification event) {
        final UUID playerId = event.getPlayerId();

        this.playerManager.remove(playerId);

        this.server.getPlayer(playerId).ifPresent(player ->
                player.disconnect(ColorUtils.color(
                        "<red>Your data has been purged"
                )));
    }
}
