// package: com.planetrealms.proxy.test.listeners
package com.planetrealms.proxy.test.listeners;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.testevents.proxy.PlayerQueueStatus;
import com.planetrealms.testevents.proxy.impl.GetPlayerQueueStatusEvent;
import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public final class GetPlayerQueueStatusTestListener implements RPCEventSubscriber<GetPlayerQueueStatusEvent> {

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull GetPlayerQueueStatusEvent event) {
        // Default/fallback implementation. Replace with your queue manager integration.
        Player player = PRProxy.INSTANCE.getServer().getPlayer(event.getPlayerName()).orElse(null);

        PlayerQueueStatus result;
        if (player != null) {
            // Player is online — not queued
            result = new PlayerQueueStatus(false, 0, null, null, 0);
        } else {
            result = new PlayerQueueStatus(
                    PRProxy.INSTANCE.getServerQueue().contains(player.getUniqueId()),
                    PRProxy.INSTANCE.getServerQueue().position(player.getUniqueId()),
                    "FIXME",
                    "FIXME",
                    0
            );
        }

        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, result));
    }
}
