package com.planetrealms.proxy.player.listener.upstream;

import com.velocitypowered.api.proxy.ProxyServer;
import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.player.UpstreamPlayerPurgeEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlayerPurgeEvent.class)
public class UpstreamPlayerPurgeListener implements ProtocolEventSubscriber<UpstreamPlayerPurgeEvent> {
    private final ProxyServer server = INSTANCE.getServer();
    private final PRProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerPurgeEvent event) {
        final UUID playerId = event.getPlayerId();

        this.playerManager.remove(playerId);

        this.server.getPlayer(playerId).ifPresent(player ->
                player.disconnect(ColorUtils.color(
                        "<red>Your data has been purged"
                )));
    }
}
