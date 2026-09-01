package com.planetrealms.proxy.connection.queue;

import com.planetrealms.proxy.server.BackendServerType;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Represents a player waiting in the queue to be routed to a backend server.
 */
public record QueuedPlayer(
        @NotNull UUID playerId,
        /*
          The type of backend server the player is waiting to connect to.
         */
        @NotNull BackendServerType targetType,
        /*
          The priority of the player in the queue.
         */
        int priority,
        /*
          The timestamp when the player was added to the queue.
         */
        long queuedAt
) {
}