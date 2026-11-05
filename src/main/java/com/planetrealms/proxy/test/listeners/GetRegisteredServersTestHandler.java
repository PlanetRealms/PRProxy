package com.planetrealms.proxy.test.listeners;

import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.planetrealms.testevents.proxy.request.GetRegisteredServersRequest;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

public final class GetRegisteredServersTestHandler  {
    private final GameServerManager gameServerManager = PRProxy.INSTANCE.getGameServerManager();

    public @NotNull CompletableFuture<Set<String>> handle(@NotNull GetRegisteredServersRequest event) {
        return CompletableFuture.completedFuture(gameServerManager.getKeys());
    }
}
