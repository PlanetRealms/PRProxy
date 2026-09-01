package com.planetrealms.proxy.connection.queue.priority;

import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Range;

/**
 * An interface for resolving queue priority for players in a queue system.
 */
public interface QueuePriorityResolver {

    /**
     * Resolves the queue priority for a given player.
     *
     * @param player The player for whom to resolve the queue priority.
     * @return The resolved queue priority as an integer. The higher the value, the higher the priority in the queue.
     * If value is {@code -1} the player should be allowed to bypass the queue entirely
     */
    @Range(from = -1, to = Integer.MAX_VALUE)
    int resolve(@NotNull PRProxyPlayer player);
}