package com.planetrealms.proxy.connection;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.BackendServerManager;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class ConnectionRouter {
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();
    private final ServerQueue serverQueue;

    public ConnectionRouter(@NotNull ServerQueue serverQueue) {
        this.serverQueue = serverQueue;
    }

    public @NotNull Optional<RegisteredServer> chooseInitialServer(
            @NotNull PRProxyPlayer player,
            @NotNull ProtocolServerType targetType
    ) {
        Optional<RegisteredServer> target = backendServerManager.findBestServer(player, targetType);
        if (target.isPresent()) {
            DEBUG_LOGGER.info(DebugSourceImpl.SERVER_ROUTING,
                    "Initial route found for " + player.getPlayerId()
                            + ": " + target.get().getServerInfo().getName());
            return target;
        }

        DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                "No initial route for " + player.getPlayerId()
                        + "; target=" + targetType + ". Player must wait in Limbo.");
        return backendServerManager.findBestServer(player, ProtocolServerType.LIMBO);
    }

    public void queue(@NotNull PRProxyPlayer player,
                      @NotNull ProtocolServerType targetType,
                      @NotNull QueuePriority priority) {
        if (priority.bypassesQueue()) {
            DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                    "Player " + player.getPlayerId() + " bypasses queue");
            return;
        }
        serverQueue.add(new QueuedPlayer(
                player.getPlayerId(), targetType, priority, System.currentTimeMillis()));
    }

    public void connect(@NotNull Player player, @NotNull RegisteredServer target) {
        DEBUG_LOGGER.info(DebugSourceImpl.SERVER_ROUTING,
                "Connecting player " + player.getUniqueId()
                        + " to " + target.getServerInfo().getName());
        player.createConnectionRequest(target).connectWithIndication()
                .thenAccept(success -> DEBUG_LOGGER.info(
                        DebugSourceImpl.SERVER_ROUTING,
                        "Connection result for " + player.getUniqueId()
                                + " to " + target.getServerInfo().getName()
                                + ": successful=" + success));
    }
}