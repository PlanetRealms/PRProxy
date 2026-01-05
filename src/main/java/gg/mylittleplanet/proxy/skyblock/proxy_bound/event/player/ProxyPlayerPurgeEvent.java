package gg.mylittleplanet.proxy.skyblock.proxy_bound.event.player;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@MLPProxyEvent("player_purge")
public class ProxyPlayerPurgeEvent extends ProxyPlayerEvent {
    public ProxyPlayerPurgeEvent(@NotNull UUID playerId) {
        super(playerId);
    }
}
