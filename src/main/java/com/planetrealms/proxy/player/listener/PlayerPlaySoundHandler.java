package com.planetrealms.proxy.player.listener;

import com.velocitypowered.api.proxy.ProxyServer;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.communication.player.PlayerPlaySoundNotification;
import com.planetrealms.proxy.PRProxy;
import org.jetbrains.annotations.NotNull;

public class PlayerPlaySoundHandler  {
    private final ProxyServer proxyServer = PRProxy.INSTANCE.getServer();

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
