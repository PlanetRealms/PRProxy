// package: com.planetrealms.proxy.test.listeners
package com.planetrealms.proxy.test.listeners;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.server.BackendServerManager;
import com.planetrealms.testevents.proxy.impl.GetRegisteredServersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public final class GetRegisteredServersTestListener implements RPCEventSubscriber<GetRegisteredServersEvent> {
    private final BackendServerManager backendServerManager = PRProxy.INSTANCE.getBackendServerManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull GetRegisteredServersEvent event) {
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, backendServerManager.getKeys()));
    }
}
