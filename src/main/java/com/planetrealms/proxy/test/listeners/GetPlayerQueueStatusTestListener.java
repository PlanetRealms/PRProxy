// package: com.planetrealms.proxy.test.listeners
package com.planetrealms.proxy.test.listeners;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.player.connection.queue.ServerQueueManager;
import com.planetrealms.proxy.server.downstream.GameServerType;
import com.planetrealms.testevents.proxy.PlayerQueueStatus;
import com.planetrealms.testevents.proxy.impl.GetPlayerQueueStatusEvent;
import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class GetPlayerQueueStatusTestListener implements RPCEventSubscriber<GetPlayerQueueStatusEvent> {
    private final ServerQueueManager serverQueueManager = PRProxy.INSTANCE.getServerQueueManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull GetPlayerQueueStatusEvent event) {
        Player player = PRProxy.INSTANCE.getServer().getPlayer(event.getPlayerName()).orElse(null);

        if (player == null)
            // Player is offline — not queued
            return CompletableFuture.completedFuture(RPCResponse.forEvent(
                    event,
                    new PlayerQueueStatus(false, -1, null)
            ));

        final UUID playerId = player.getUniqueId();
        final GameServerType serverType = serverQueueManager.getQueuedServerType(playerId);
        final PlayerQueueStatus result = new PlayerQueueStatus(
                serverQueueManager.isQueued(playerId),
                serverQueueManager.position(playerId),
                serverType != null ? serverType.name() : null
        );

        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, result));
    }
}
