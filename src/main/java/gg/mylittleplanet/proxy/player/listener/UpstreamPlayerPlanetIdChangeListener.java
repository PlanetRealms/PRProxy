package gg.mylittleplanet.proxy.player.listener;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.protocol.event.player.UpstreamPlayerPlanetIdChangeEvent;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

public class UpstreamPlayerPlanetIdChangeListener implements EventSubscriber<UpstreamPlayerPlanetIdChangeEvent> {
    private final MLPProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void onEvent(@NotNull UpstreamPlayerPlanetIdChangeEvent event) {
        this.playerManager.setPlayerPlanetId(event.getPlayerId(), event.getNewPlanetId());
    }
}
