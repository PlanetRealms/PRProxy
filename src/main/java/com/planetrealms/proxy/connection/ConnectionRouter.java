package com.planetrealms.proxy.connection;

import com.planetrealms.proxy.connection.queue.ServerQueueManager;
import com.planetrealms.proxy.server.BackendServerType;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.BackendServerManager;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * Separates network admission from server selection.
 */
@RequiredArgsConstructor
public class ConnectionRouter {
    private final BackendServerManager backendServerManager;
    private final ServerQueueManager serverQueueManager;

    public @Nullable RegisteredServer chooseInitialServer(
            @NotNull PRProxyPlayer player,
            @Nullable BackendServerType targetType
    ) {
        System.out.println("VELOCITY CONFIG = " + INSTANCE.getServer().getConfiguration().getAttemptConnectionOrder());
        if (targetType == null || targetType == BackendServerType.LIMBO)
            targetType = BackendServerType.LOBBY;

        final RegisteredServer target = backendServerManager.findBestInitialServer(player, targetType);

        if (target == null) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SERVER_ROUTING,
                    "No initial server available for player " + player.getPlayerId()
                            + " of type " + targetType + ". Player should enter the queue."
            );
            serverQueueManager.queue(player, targetType);
            return backendServerManager.findBestServer(player, BackendServerType.LIMBO);
        }

        return target;
    }
}