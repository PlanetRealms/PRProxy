package com.planetrealms.proxy.player.connection.listener;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.communication.player.connection.PlayerDirectConnectNotification;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class PlayerDirectConnectServerHandler  {

    public void handle(@NotNull PlayerDirectConnectNotification event) {
        final RegisteredServer server = INSTANCE.getServer().getServer(event.getServerName()).orElse(null);
        if (server == null) return;

        INSTANCE.getServer().getPlayer(event.getPlayerId()).ifPresent(player ->
                player.createConnectionRequest(server).fireAndForget()
        );
    }
}
