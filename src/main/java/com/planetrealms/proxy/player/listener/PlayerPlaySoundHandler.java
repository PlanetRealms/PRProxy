package com.planetrealms.proxy.player.listener;

import com.planetrealms.protocol.annotation.PRNotificationListener;
import com.planetrealms.protocol.communication.NotificationHandler;

import com.velocitypowered.api.proxy.ProxyServer;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.communication.player.PlayerPlaySoundNotification;
import com.planetrealms.proxy.PRProxy;
import org.jetbrains.annotations.NotNull;

@PRNotificationListener(PlayerPlaySoundNotification.class)
public class PlayerPlaySoundHandler implements NotificationHandler<PlayerPlaySoundNotification> {
    private final ProxyServer proxyServer = PRProxy.INSTANCE.getServer();

    @Override
    public void handle(@NotNull PlayerPlaySoundNotification event) {
        event.getPlayersIds().forEach(playerId ->
                proxyServer.getPlayer(playerId)
                        .ifPresentOrElse(
                                player -> event.getSound().play(player),
                                () -> PRProxy.DEBUG_LOGGER.error(
                                        DebugSourceImpl.PROTOCOL_EVENTS,
                                        "Could not play sound for proxy player " + playerId + " - player not found!"
                                )
                        )
        );
    }
}
