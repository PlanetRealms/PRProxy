package com.planetrealms.proxy.test.listeners;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.player.connection.PlayerConnectionRouter;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.proxy.server.downstream.GameServerType;
import com.planetrealms.testevents.proxy.ProxyServer;
import com.planetrealms.testevents.proxy.impl.SendPlayerToServerEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

public final class SendPlayerToServerTestListener implements RPCEventSubscriber<SendPlayerToServerEvent> {
    private final PlayerConnectionRouter playerConnectionRouter = INSTANCE.getPlayerConnectionRouter();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull SendPlayerToServerEvent event) {
        final Player player = PRProxy.INSTANCE.getServer().getPlayer(event.getPlayerName()).orElse(null);
        final PRProxyPlayer proxyPlayer = PRProxy.INSTANCE.getProxyPlayerManager().getFromCache(player);

        if (proxyPlayer != null) {
            final GameServer chosen = playerConnectionRouter.chooseServer(proxyPlayer, GameServerType.fromProtocol(event.getTargetServerType()));
            if (chosen != null) {
                final RegisteredServer server = chosen.getRegisteredServer().orElseThrow();

                return player.createConnectionRequest(server)
                        .connectWithIndication()
                        .exceptionally(ex -> {
                            DEBUG_LOGGER.error(
                                    DebugSourceImpl.TEST,
                                    "Error while sending player " + event.getPlayerName() + " to server " + event.getTargetServerType(),
                                    ex
                            );
                            return false;
                        })
                        .thenApply(connection -> {
                            if (!connection)
                                return null;

                            final Set<String> playersOnServer = server.getPlayersConnected().stream()
                                    .map(Player::getUsername)
                                    .collect(Collectors.toUnmodifiableSet());

                            final ProtocolServerData protocolServerData = new ProtocolServerData(
                                    server.getServerInfo().getName(),
                                    event.getTargetServerType()
                            );
                            final var proxyServer = new ProxyServer(protocolServerData, playersOnServer);

                            return RPCResponse.forEvent(event, proxyServer);
                        });
            }
        }

        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, null));
    }
}
