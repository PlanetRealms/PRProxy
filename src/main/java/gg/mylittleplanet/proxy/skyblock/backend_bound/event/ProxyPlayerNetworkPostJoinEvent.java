package gg.mylittleplanet.proxy.skyblock.backend_bound.event;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Event sent to subservers when a player joins the network, and is now on a server.
 */
@Getter
@MLPProxyEvent("player_network_postjoin")
public class ProxyPlayerNetworkPostJoinEvent extends ProxyPlayerConnectionEvent {
    private final @NotNull String targetServer;

    public ProxyPlayerNetworkPostJoinEvent(@NotNull UUID playerId,
                                           @NotNull String playerName,
                                           @NotNull String targetServer) {
        super(playerId, playerName);
        this.targetServer = targetServer;
    }
}
