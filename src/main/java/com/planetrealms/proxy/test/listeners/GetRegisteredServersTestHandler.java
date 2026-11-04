package com.planetrealms.proxy.test.listeners;

import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.planetrealms.proxy.test.requests.GetRegisteredServersTestRequest;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

public final class GetRegisteredServersTestHandler  {
    private final GameServerManager gameServerManager = PRProxy.INSTANCE.getGameServerManager();

    public @NotNull CompletableFuture<Set<String>> handle(@NotNull GetRegisteredServersTestRequest event) {
        return CompletableFuture.completedFuture(gameServerManager.getKeys());
    }
}
