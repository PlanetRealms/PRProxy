package com.planetrealms.proxy.test.listeners;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.testevents.proxy.GetPlayerServerEvent;
import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public final class GetPlayerServerTestListener implements RPCEventSubscriber<GetPlayerServerEvent> {

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull GetPlayerServerEvent event) {
        final var result = PRProxy.INSTANCE.getServer().getPlayer(event.getPlayerName())
                .flatMap(Player::getCurrentServer)
                .map(connection -> connection.getServerInfo().getName())
                .orElse(null);
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, result));
    }
}