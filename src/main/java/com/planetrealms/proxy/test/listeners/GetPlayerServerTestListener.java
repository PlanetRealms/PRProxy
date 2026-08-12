package com.planetrealms.proxy.test.listeners;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.server.BackendServerManager;
import com.planetrealms.testevents.proxy.ProxyServer;
import com.planetrealms.testevents.proxy.impl.GetPlayerServerEvent;
import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public final class GetPlayerServerTestListener implements RPCEventSubscriber<GetPlayerServerEvent> {
    private final BackendServerManager backendServerManager = PRProxy.INSTANCE.getBackendServerManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull GetPlayerServerEvent event) {
        final ProxyServer result = PRProxy.INSTANCE.getServer().getPlayer(event.getPlayerName())
                .flatMap(Player::getCurrentServer)
                .map(connection -> {
                    final ProtocolServerData serverData = backendServerManager.get(connection.getServerInfo().getName());
                    
                    return new ProxyServer(
                            serverData,
                            connection.getServer().getPlayersConnected().stream()
                                    .map(Player::getUsername)
                                    .collect(Collectors.toUnmodifiableSet())
                    );
                })
                .orElse(null);
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, result));
    }
}