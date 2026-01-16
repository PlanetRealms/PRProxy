package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener.player;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.skyblock.player.MLPProxyPlayerManager;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.player.ProxyPlayerPlanetIdChangeEvent;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(ProxyPlayerPlanetIdChangeEvent.class)
public class ProxyPlayerPlanetIdChangeListener implements EventSubscriber<ProxyPlayerPlanetIdChangeEvent> {
    private final MLPProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void onEvent(@NotNull ProxyPlayerPlanetIdChangeEvent event) {
        this.playerManager.setPlayerPlanetId(event.getPlayerId(), event.getNewPlanetId());
    }
}
