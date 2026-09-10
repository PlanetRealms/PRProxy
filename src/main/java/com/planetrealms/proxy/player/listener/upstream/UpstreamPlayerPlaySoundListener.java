package com.planetrealms.proxy.player.listener.upstream;

import com.velocitypowered.api.proxy.ProxyServer;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.player.UpstreamPlayerPlaySoundEvent;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import org.jetbrains.annotations.NotNull;

@PRRemoteListener(UpstreamPlayerPlaySoundEvent.class)
public class UpstreamPlayerPlaySoundListener implements ProtocolEventSubscriber<UpstreamPlayerPlaySoundEvent> {
    private final ProxyServer proxyServer = PRProxy.INSTANCE.getServer();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerPlaySoundEvent event) {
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
