package com.planetrealms.proxy.player.listener.upstream;

import com.velocitypowered.api.proxy.ProxyServer;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.player.UpstreamPlayerSendMessageEvent;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import org.jetbrains.annotations.NotNull;

@PRRemoteListener(UpstreamPlayerSendMessageEvent.class)
public class UpstreamPlayerSendMessageListener implements ProtocolEventSubscriber<UpstreamPlayerSendMessageEvent> {
    private final ProxyServer proxyServer = PRProxy.INSTANCE.getServer();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerSendMessageEvent event) {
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
