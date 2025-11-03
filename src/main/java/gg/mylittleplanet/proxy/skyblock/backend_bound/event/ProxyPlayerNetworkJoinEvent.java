package gg.mylittleplanet.proxy.skyblock.backend_bound.event;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Event sent to subservers when a player joins the network.
 */
@MLPProxyEvent("player_network_join")
public class ProxyPlayerNetworkJoinEvent extends ProxyPlayerConnectionEvent {

    public ProxyPlayerNetworkJoinEvent(@NotNull UUID playerId, @NotNull String playerName) {
        super(playerId, playerName);
    }
}
