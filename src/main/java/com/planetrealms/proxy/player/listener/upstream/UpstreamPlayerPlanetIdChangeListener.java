package com.planetrealms.proxy.player.listener.upstream;

import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.player.UpstreamPlayerPlanetIdChangeEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlayerPlanetIdChangeEvent.class)
public class UpstreamPlayerPlanetIdChangeListener implements ProtocolEventSubscriber<UpstreamPlayerPlanetIdChangeEvent> {
    private final PRProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerPlanetIdChangeEvent event) {
        this.playerManager.setPlayerPlanetId(event.getPlayerId(), event.getNewPlanetId());
    }
}
