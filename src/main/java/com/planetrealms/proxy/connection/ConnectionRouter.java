package com.planetrealms.proxy.connection;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.PRConfig.SocialBalance;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.BackendServerManager;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * Separates network admission from server selection.
 */
public class ConnectionRouter {

    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();
    private final ServerQueue serverQueue;

    public ConnectionRouter(@NotNull ServerQueue serverQueue) {
        this.serverQueue = serverQueue;
    }

    /**
     * Returns true only for a player entering the network for the first time.
     */
    public boolean mustQueueNetworkJoin(@NotNull QueuePriority priority) {
        if (priority.bypassesQueue()) return false;

        int onlinePlayers = backendServerManager.getActiveNetworkPlayerCount();
        int softCap = SocialBalance.SOFT_CAP.get();
        return onlinePlayers >= softCap;
    }
    
    public @NotNull Optional<RegisteredServer> chooseInitialServer(
            @NotNull PRProxyPlayer player,
            @NotNull ProtocolServerType targetType
    ) {
        Optional<RegisteredServer> target =
                backendServerManager.findBestInitialServer(
                        player,
                        targetType
                );

        if (target.isPresent()) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SERVER_ROUTING,
                    "Initial route found for "
                            + player.getPlayerId()
                            + ": "
                            + target.get().getServerInfo().getName()
            );
        } else {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.QUEUE,
                    "No social server below soft-cap for "
                            + player.getPlayerId()
                            + "; player must wait in Limbo"
            );
        }

        return target;
    }

    public void queue(
            @NotNull PRProxyPlayer player,
            @NotNull ProtocolServerType targetType,
            @NotNull QueuePriority priority
    ) {
        if (priority.bypassesQueue()) return;

        serverQueue.add(new QueuedPlayer(
                player.getPlayerId(),
                targetType,
                priority,
                System.currentTimeMillis()
        ));
    }

    public void connect(
            @NotNull Player player,
            @NotNull RegisteredServer target
    ) {
        player.createConnectionRequest(target).connectWithIndication()
                .thenAccept(success -> DEBUG_LOGGER.info(
                        DebugSourceImpl.SERVER_ROUTING,
                        "Connection result for " + player.getUniqueId()
                                + " to " + target.getServerInfo().getName()
                                + ": successful=" + success
                ));
    }
}