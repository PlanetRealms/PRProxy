package com.planetrealms.proxy.player.listener;

import com.velocitypowered.api.proxy.ProxyServer;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.communication.player.PlayerSendMessageNotification;
import com.planetrealms.proxy.PRProxy;
import org.jetbrains.annotations.NotNull;

public class PlayerSendMessageHandler  {
    private final ProxyServer proxyServer = PRProxy.INSTANCE.getServer();

    public void handle(@NotNull PlayerSendMessageNotification event) {
        event.getPlayersIds().forEach(playerId ->
                proxyServer.getPlayer(playerId)
                        .ifPresentOrElse(
                                player -> player.sendMessage(event.getMessage()),
                                () -> PRProxy.DEBUG_LOGGER.error(
                                        DebugSourceImpl.PROTOCOL_EVENTS,
                                        "Could not play message for proxy player " + playerId + " - player not found!"
                                )
                        )
        );
    }
}
