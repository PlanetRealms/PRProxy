package com.planetrealms.proxy.connection.queue;

import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;

public class DefaultQueuePriorityResolver implements QueuePriorityResolver {

    @Override
    public @NotNull QueuePriority resolve(@NotNull PRProxyPlayer player) {
        return QueuePriority.DEFAULT;
    }
}