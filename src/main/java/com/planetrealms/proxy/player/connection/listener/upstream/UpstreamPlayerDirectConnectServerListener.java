package com.planetrealms.proxy.player.connection.listener.upstream;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.player.connection.UpstreamPlayerDirectConnectServerEvent;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlayerDirectConnectServerEvent.class)
public class UpstreamPlayerDirectConnectServerListener implements ProtocolEventSubscriber<UpstreamPlayerDirectConnectServerEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerDirectConnectServerEvent event) {
        final RegisteredServer server = INSTANCE.getServer().getServer(event.getServerName()).orElse(null);
        if (server == null) return;

        INSTANCE.getServer().getPlayer(event.getPlayerId()).ifPresent(player ->
                player.createConnectionRequest(server).fireAndForget()
        );
    }
}
