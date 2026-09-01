// package: com.planetrealms.proxy.test.listeners
package com.planetrealms.proxy.test.listeners;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.BackendServerManager;
import com.planetrealms.proxy.server.BackendServerType;
import com.planetrealms.testevents.proxy.ProxyServer;
import com.planetrealms.testevents.proxy.impl.SendPlayerToServerEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

public final class SendPlayerToServerTestListener implements RPCEventSubscriber<SendPlayerToServerEvent> {
    private final BackendServerManager backendServerManager = PRProxy.INSTANCE.getBackendServerManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull SendPlayerToServerEvent event) {
        final Player player = PRProxy.INSTANCE.getServer().getPlayer(event.getPlayerName()).orElse(null);
        final PRProxyPlayer proxyPlayer = PRProxy.INSTANCE.getProxyPlayerManager().getFromCache(player);

        if (proxyPlayer != null) {
            final RegisteredServer chosen = backendServerManager.findBestServer(proxyPlayer, BackendServerType.getServerType(event.getTargetServerType()));
            if (chosen != null) {
                final CompletableFuture<RPCResponse<?>> future = player.createConnectionRequest(chosen)
                        .connectWithIndication()
                        .thenApply(connection -> {
                            if (!connection)
                                return null;

                            final Set<String> playersOnServer = chosen.getPlayersConnected().stream()
                                    .map(Player::getUsername)
                                    .collect(Collectors.toUnmodifiableSet());

                            final ProtocolServerData protocolServerData = new ProtocolServerData(
                                    chosen.getServerInfo().getName(),
                                    event.getTargetServerType()
                            );
                            final var proxyServer = new ProxyServer(protocolServerData, playersOnServer);

                            return RPCResponse.forEvent(event, proxyServer);
                        });

                future.exceptionally(ex -> {
                    DEBUG_LOGGER.error(
                            DebugSourceImpl.TEST,
                            "Error while sending player " + event.getPlayerName() + " to server " + event.getTargetServerType(),
                            ex
                    );
                    return RPCResponse.forEvent(event, null);
                });

                return future;
            }
        }

        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, null));
    }
}
