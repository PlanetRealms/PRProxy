package com.planetrealms.proxy.server.downstream.balancing;

import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

public interface BalancedServerFinder<S extends GameServer> {

    /**
     * Used for normal server switches.
     * <p>
     * The soft-cap is not an admission restriction here.
     * A server above the soft-cap may still be selected if it has
     * the best overall score.
     */
    @Nullable S findServer(
            @NotNull final PRProxyPlayer player,
            @NotNull final Collection<@NotNull S> servers
    );

    /**
     * Used only when the player is initially joining the network.
     * <p>
     * The implementation must only return a server below its individual
     * soft-cap. An empty result means the player should enter the queue.
     */
    default @Nullable S findInitialServer(
            @NotNull final PRProxyPlayer player,
            @NotNull final Collection<@NotNull S> servers
    ) {
        return this.findServer(player, servers);
    }
}