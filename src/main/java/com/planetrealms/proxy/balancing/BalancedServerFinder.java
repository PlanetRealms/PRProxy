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
     *
     * The soft-cap is not an admission restriction here.
     * A server above the soft-cap may still be selected if it has
     * the best overall score.
     */
    @Nullable
    RegisteredServer findServer(
            @NotNull PRProxyPlayer player,
            @NotNull List<@NotNull ProtocolServerData> servers
    );

    /**
     * Used only when the player is initially joining the network.
     *
     * The implementation must only return a server below its individual
     * soft-cap. An empty result means the player should enter the queue.
     */
    @Nullable
    default RegisteredServer findInitialServer(
            @NotNull PRProxyPlayer player,
            @NotNull List<@NotNull ProtocolServerData> servers
    ) {
        return findServer(player, servers);
    }
}