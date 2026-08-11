package com.planetrealms.proxy.connection;

import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;

public interface QueuePriorityResolver {
    @NotNull QueuePriority resolve(@NotNull PRProxyPlayer player);
}