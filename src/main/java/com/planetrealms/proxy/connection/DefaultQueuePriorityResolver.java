package com.planetrealms.proxy.connection;

import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;

public class DefaultQueuePriorityResolver implements QueuePriorityResolver {

    @Override
    public @NotNull QueuePriority resolve(@NotNull PRProxyPlayer player) {
        return QueuePriority.DEFAULT;
    }
}