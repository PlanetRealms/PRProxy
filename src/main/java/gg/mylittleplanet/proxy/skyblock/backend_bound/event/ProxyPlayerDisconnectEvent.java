package gg.mylittleplanet.proxy.skyblock.backend_bound.event;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@MLPProxyEvent("player_disconnect")
public class ProxyPlayerDisconnectEvent extends ProxyPlayerConnectionEvent {
    public ProxyPlayerDisconnectEvent(@NotNull UUID playerId, @NotNull String playerName) {
        super(playerId, playerName);
    }
}
