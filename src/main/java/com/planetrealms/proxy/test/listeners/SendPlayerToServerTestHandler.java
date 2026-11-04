package com.planetrealms.proxy.test.listeners;

import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.player.connection.PlayerConnectionRouter;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.proxy.server.downstream.GameServerType;
import com.planetrealms.testevents.proxy.ProxyServer;
import com.planetrealms.proxy.test.requests.SendPlayerToServerTestRequest;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

public final class SendPlayerToServerTestHandler  {
    private final PlayerConnectionRouter playerConnectionRouter = INSTANCE.getPlayerConnectionRouter();

    public @NotNull CompletableFuture<ProxyServer> handle(@NotNull SendPlayerToServerTestRequest event) {
        final com.velocitypowered.api.proxy.ProxyServer server = INSTANCE.getServer();
        final Player player = server.getPlayer(event.getPlayerName()).orElse(null);
        if (player == null) {
            return CompletableFuture.completedFuture(null);
        }
        final PRProxyPlayer proxyPlayer = INSTANCE.getProxyPlayerManager().getFromCache(player);
        final ProtocolServerType protocolServerType = event.getTargetServerType();

        if (proxyPlayer == null) 
            return CompletableFuture.completedFuture(null);
        
        if (GameServerType.isProtocolType(protocolServerType)) {
            final GameServer chosen = playerConnectionRouter.chooseServer(proxyPlayer, GameServerType.fromProtocol(protocolServerType));
            if (chosen != null) {
                final RegisteredServer registeredServer = chosen.getRegisteredServer().orElseThrow();

                return player.createConnectionRequest(registeredServer)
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

                            final Set<String> playersOnServer = registeredServer.getPlayersConnected().stream()
                                    .map(Player::getUsername)
                                    .collect(Collectors.toUnmodifiableSet());

                            final var proxyServer = new ProxyServer(chosen.getServerId(), protocolServerType, playersOnServer);

                            return proxyServer;
                        });
            }
            return CompletableFuture.completedFuture(null);
        } else {
            return switch (protocolServerType) {
                case QUEUE -> CompletableFuture.completedFuture(this.getNonGameServer(PRConfig.QUEUE_SERVER.get(), ProtocolServerType.QUEUE));
                case AUTH -> CompletableFuture.completedFuture(this.getNonGameServer(PRConfig.AUTH_SERVER.get(), ProtocolServerType.AUTH));
                default -> CompletableFuture.completedFuture(null);
            };
        }
    }


    private ProxyServer getNonGameServer(@NotNull String serverId, @NotNull ProtocolServerType protocolServerType) {
        final com.velocitypowered.api.proxy.ProxyServer server = INSTANCE.getServer();
        final RegisteredServer registeredServer = server.getServer(serverId).orElse(null);

        if (registeredServer != null) {
            final Set<String> playersOnServer = registeredServer.getPlayersConnected().stream()
                    .map(Player::getUsername)
                    .collect(Collectors.toUnmodifiableSet());

            return new ProxyServer(serverId, protocolServerType, playersOnServer);
        }

        return null;

    }
}
