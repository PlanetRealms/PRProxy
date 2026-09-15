package com.planetrealms.proxy.player.connection.queue;

import com.planetrealms.commons.data.DataMapManager;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.player.connection.queue.priority.PermissionQueuePriorityResolver;
import com.planetrealms.proxy.player.connection.queue.priority.QueuePriorityResolver;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.downstream.GameServerType;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Range;
import org.jspecify.annotations.NonNull;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

public class PlayerConnectionQueueManager extends DataMapManager<GameServerType, PlayerConnectionQueue> {
    private final QueuePriorityResolver priorityResolver = new PermissionQueuePriorityResolver();
    private final @NotNull ProxyServer server;

    public PlayerConnectionQueueManager(@NotNull ProxyServer proxyServer) {
        super(Stream.of(GameServerType.LOBBY, GameServerType.NETHER, GameServerType.PLANETS)
                .collect(
                        Collectors.toMap(
                                Function.identity(),
                                PlayerConnectionQueue::new
                        )
                )
        );
        this.server = proxyServer;
    }

    public void startAll() {
        this.getValues().forEach(PlayerConnectionQueue::start);
    }

    /**
     * Queues a player for a specific game server type.
     *
     * @param player     The player to queue.
     * @param targetType The type of game server the player is queuing for.
     * @return An Optional containing the RegisteredServer if the queue server is registered, or an empty Optional if not.
     * @implSpec This method does not move the player to the queue server; it only adds them to the appropriate server queue.
     * The actual transfer should be handled by the caller after checking the returned Optional.
     */
    public @NotNull Optional<@NotNull RegisteredServer> queue(
            @NotNull PRProxyPlayer player,
            @NotNull GameServerType targetType
    ) {
        final Optional<RegisteredServer> optServer = this.server.getServer(PRConfig.QUEUE_SERVER.get());

        if (optServer.isPresent()) {
            final RegisteredServer queueServer = optServer.get();
            DEBUG_LOGGER.info(
                    DebugSourceImpl.PLAYER_CONNECTION_QUEUE,
                    "Sending player " + player.getPlayerName() + " to queue server " + queueServer.getServerInfo().getName()
            );

            final int priority = priorityResolver.resolve(player);

            final var serverQueue = this.get(targetType);
            serverQueue.add(new QueuedPlayer(
                    player.getPlayerId(),
                    targetType,
                    priority,
                    System.currentTimeMillis()
            ));
            return optServer;
        }

        DEBUG_LOGGER.error(
                DebugSourceImpl.PLAYER_CONNECTION_QUEUE,
                "Queue server " + PRConfig.QUEUE_SERVER.get() + " is not registered. Cannot send player " + player.getPlayerName() + " to queue."
        );
        return optServer;
    }

    @Override
    public @NotNull PlayerConnectionQueue get(@NonNull GameServerType key) {
        return super.getOrThrow(key, () -> new IllegalArgumentException("No queue for server type: " + key));
    }

    /**
     * Checks if a player is currently queued in any of the server queues.
     *
     * @param playerId The UUID of the player to check.
     * @return true if the player is queued in any server queue, false otherwise.
     */
    public boolean isQueued(@NotNull UUID playerId) {
        return this.getValues().stream()
                .anyMatch(queue -> queue.position(playerId) >= 0);
    }

    /**
     * Gets the position of a player in any of the server queues.
     *
     * @param playerId The UUID of the player to check.
     * @return The position of the player in the queue, or -1 if not queued.
     */
    @Range(from = -1, to = Integer.MAX_VALUE)
    public int position(@NotNull UUID playerId) {
        return this.getValues().stream()
                .mapToInt(queue -> queue.position(playerId))
                .filter(pos -> pos >= 0)
                .findFirst()
                .orElse(-1);
    }

    /**
     * Gets the server type of the queue in which a player is currently queued.
     *
     * @param playerId The UUID of the player to check.
     * @return The server type of the queue, or null if the player is not queued.
     */
    public @Nullable GameServerType getQueuedServerType(@NotNull UUID playerId) {
        return this.getValues().stream()
                .filter(queue -> queue.position(playerId) >= 0)
                .map(PlayerConnectionQueue::getServerType)
                .findFirst()
                .orElse(null);
    }
}
