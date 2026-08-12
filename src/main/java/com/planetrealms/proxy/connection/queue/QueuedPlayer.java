package com.planetrealms.proxy.connection.queue;

import com.planetrealms.protocol.server.ProtocolServerType;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public record QueuedPlayer(
        @NotNull UUID playerId,
        @NotNull ProtocolServerType targetType,
        @NotNull QueuePriority priority,
        long queuedAt
) {
}