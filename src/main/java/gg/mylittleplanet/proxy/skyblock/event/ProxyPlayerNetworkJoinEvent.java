package gg.mylittleplanet.proxy.skyblock.event;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Event sent to subservers when a player joins the network.
 */
public class ProxyPlayerNetworkJoinEvent extends ProxyPlayerConnectionEvent {

    public ProxyPlayerNetworkJoinEvent(@NotNull UUID playerId, @NotNull String playerName) {
        super(playerId, playerName);
    }

    @Override
    public @NotNull String getEventId() {
        return "player_network_join";
    }
}
