package com.planetrealms.proxy.player.listener.upstream;

import com.velocitypowered.api.proxy.ProxyServer;
import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.player.UpstreamPlayerBroadcastEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlayerBroadcastEvent.class)
public class UpstreamPlayerBroadcastListener implements ProtocolEventSubscriber<UpstreamPlayerBroadcastEvent> {
    private final ProxyServer server = INSTANCE.getServer();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerBroadcastEvent event) {
        final Component component = event.getMessage();

        this.server.getAllPlayers()
                .forEach(player -> player.sendMessage(component));
    }
}
