package gg.mylittleplanet.proxy.skyblock.backend_bound.event;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Event sent to subservers when a player joins the network, and is now on a server.
 */
@Getter
@MLPProxyEvent("player_switch_server")
public class ProxyPlayerSwitchServerEvent extends ProxyPlayerConnectionEvent {
    private final @NotNull String previousServer;
    private final @NotNull String targetServer;
    private final boolean redirected;

    public ProxyPlayerSwitchServerEvent(@NotNull UUID playerId,
                                        @NotNull String playerName,
                                        @NotNull String previousServer,
                                        @NotNull String targetServer,
                                        boolean redirected) {
        super(playerId, playerName);
        this.previousServer = previousServer;
        this.targetServer = targetServer;
        this.redirected = redirected;
    }
}
