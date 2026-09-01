package com.planetrealms.proxy.balancing;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public interface BalancedServerFinder {

    /**
     * Used for normal server switches.
     * <p>
     * The soft-cap is not an admission restriction here.
     * A server above the soft-cap may still be selected if it has
     * the best overall score.
     */
    @Nullable RegisteredServer findServer(
            @NotNull final PRProxyPlayer player,
            @NotNull final List<@NotNull ProtocolServerData> servers
    );

    /**
     * Used only when the player is initially joining the network.
     * <p>
     * The implementation must only return a server below its individual
     * soft-cap. An empty result means the player should enter the queue.
     */
    default @Nullable RegisteredServer findInitialServer(
            @NotNull final PRProxyPlayer player,
            @NotNull final List<@NotNull ProtocolServerData> servers
    ) {
        return this.findServer(player, servers);
    }
}