package com.planetrealms.proxy.test.listeners;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.testevents.proxy.ProxyServer;
import com.planetrealms.testevents.proxy.impl.GetPlayerServerEvent;
import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

public final class GetPlayerServerTestListener implements RPCEventSubscriber<GetPlayerServerEvent> {

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull GetPlayerServerEvent event) {
        final ProxyServer result = INSTANCE.getServer().getPlayer(event.getPlayerName())
                .flatMap(Player::getCurrentServer)
                .map(connection -> {
                    final String serverId = connection.getServerInfo().getName();
                    final ProtocolServerType protocolServerType = this.getProtocolServerType(serverId);
                    if (protocolServerType == null) {
                        DEBUG_LOGGER.error(DebugSourceImpl.TEST, "Invalid server type for server: " + serverId);
                        return null;
                    }

                    return new ProxyServer(
                            serverId,
                            protocolServerType,
                            connection.getServer().getPlayersConnected().stream()
                                    .map(Player::getUsername)
                                    .collect(Collectors.toUnmodifiableSet())
                    );
                })
                .orElse(null);

        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, result));
    }

    private ProtocolServerType getProtocolServerType(String serverId) {
        if (PRConfig.QUEUE_SERVER.get().equalsIgnoreCase(serverId))
            return ProtocolServerType.QUEUE;

        if (PRConfig.AUTH_SERVER.get().equalsIgnoreCase(serverId))
            return ProtocolServerType.AUTH;

        final GameServer gameServer = INSTANCE.getGameServerManager().get(serverId);
        return gameServer != null
                ? gameServer.getServerType().getProtocolType()
                : null;
    }
}