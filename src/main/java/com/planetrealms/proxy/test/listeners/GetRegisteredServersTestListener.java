package com.planetrealms.proxy.test.listeners;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.planetrealms.testevents.proxy.impl.GetRegisteredServersEvent;
import org.jetbrains.annotations.NotNull;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
public final class GetRegisteredServersTestListener implements RPCEventSubscriber<GetRegisteredServersEvent> {
    private final GameServerManager gameServerManager = PRProxy.INSTANCE.getGameServerManager();
    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull GetRegisteredServersEvent event) {
        final Set<String> serverIds = gameServerManager.getKeys().stream()
                .filter(id -> event.getServerTypes() == null || event.getServerTypes().isEmpty()
                        || event.getServerTypes().contains(gameServerManager.get(id).getServerType().getProtocolType()))
                .collect(Collectors.toUnmodifiableSet());
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, serverIds));
    }
}
