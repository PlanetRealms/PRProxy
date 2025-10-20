package gg.mylittleplanet.proxy.skyblock.event;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Event sent to subservers when a player quits the network.
 */
public class ProxyPlayerNetworkQuitEvent extends ProxyPlayerConnectionEvent {

    public ProxyPlayerNetworkQuitEvent(@NotNull UUID playerId, @NotNull String playerName) {
        super(playerId, playerName);
    }

    @Override
    public @NotNull String getEventId() {
        return "player_network_quit";
    }
}
