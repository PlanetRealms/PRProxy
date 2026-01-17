package gg.mylittleplanet.proxy.player.listener.upstream;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.player.UpstreamPlayerPlanetIdChangeEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamPlayerPlanetIdChangeEvent.class)
public class UpstreamPlayerPlanetIdChangeListener implements ProtocolEventSubscriber<UpstreamPlayerPlanetIdChangeEvent> {
    private final MLPProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerPlanetIdChangeEvent event) {
        this.playerManager.setPlayerPlanetId(event.getPlayerId(), event.getNewPlanetId());
    }
}
