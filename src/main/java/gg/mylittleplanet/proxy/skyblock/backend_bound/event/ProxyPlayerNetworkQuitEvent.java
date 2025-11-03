package gg.mylittleplanet.proxy.skyblock.backend_bound.event;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Event sent to subservers when a player quits the network.
 */
@MLPProxyEvent("player_network_quit")
public class ProxyPlayerNetworkQuitEvent extends ProxyPlayerConnectionEvent {

    public ProxyPlayerNetworkQuitEvent(@NotNull UUID playerId, @NotNull String playerName) {
        super(playerId, playerName);
    }
}
