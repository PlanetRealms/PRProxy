package com.planetrealms.proxy.test.listeners;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.player.connection.queue.PlayerConnectionQueueManager;
import com.planetrealms.proxy.server.downstream.GameServerType;
import com.planetrealms.testevents.proxy.PlayerQueueSnapshot;
import com.planetrealms.testevents.proxy.impl.GetPlayerQueueStateEvent;
import org.jetbrains.annotations.NotNull;
import java.util.concurrent.CompletableFuture;
public final class GetPlayerQueueStateTestListener implements RPCEventSubscriber<GetPlayerQueueStateEvent> {
    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull GetPlayerQueueStateEvent event) {
        final var player = PRProxy.INSTANCE.getServer().getPlayer(event.getPlayerName()).orElse(null);
        if (player == null)
            return CompletableFuture.completedFuture(RPCResponse.forEvent(event, new PlayerQueueSnapshot(-1, null)));
        final PlayerConnectionQueueManager manager = PRProxy.INSTANCE.getPlayerConnectionQueueManager();
        final int position = manager.position(player.getUniqueId());
        final GameServerType target = manager.getQueuedServerType(player.getUniqueId());
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event,
                new PlayerQueueSnapshot(position, target != null ? target.getProtocolType() : null)));
    }
}
