package com.planetrealms.proxy.connection.queue;

import com.planetrealms.commons.data.DataMapManager;
import com.planetrealms.proxy.connection.queue.priority.PermissionQueuePriorityResolver;
import com.planetrealms.proxy.connection.queue.priority.QueuePriorityResolver;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.downstream.GameServerType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Range;
import org.jspecify.annotations.NonNull;

import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ServerQueueManager extends DataMapManager<GameServerType, ServerQueue> {
    private final QueuePriorityResolver priorityResolver = new PermissionQueuePriorityResolver();

    public ServerQueueManager() {
        super(Stream.of(GameServerType.LOBBY, GameServerType.NETHER, GameServerType.PLANETS)
                .collect(
                        Collectors.toMap(
                                Function.identity(),
                                ServerQueue::new
                        )
                ));
    }

    public void startAll() {
        this.getValues().forEach(ServerQueue::start);
    }

    public void queue(
            @NotNull PRProxyPlayer player,
            @NotNull GameServerType targetType
    ) {
        final int priority = priorityResolver.resolve(player);
        // FIXME this won't skip the line!!
        //  WE WILL PROBABLY NEED TO RETURN SOMETHING ELSE THAN NULL IF THE SERVER IS FULL. WE SHOULD PROBABLY STILL RETURN THE MOST SUITABLE SERVER
        //  WRAPPED IN A CLASS WITH AN ENUM STATUS SAYING IF IT'S FULL OR WHATEVER. THEN THE CONNECTION ROUTER CAN DECIDE WHAT TO DO WITH THAT INFORMATION. 
        //  MAYBE IT WILL STILL CONNECT THE PLAYER TO THE SERVER, OR MAYBE IT WILL QUEUE THEM DEPENING ON THEIR PRIORITY
//        if (priority == -1) return;
        
        final var serverQueue = this.get(targetType);
        serverQueue.add(new QueuedPlayer(
                player.getPlayerId(),
                targetType,
                priority,
                System.currentTimeMillis()
        ));
    }

    @Override
    public @NotNull ServerQueue get(@NonNull GameServerType key) {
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
                .map(ServerQueue::getServerType)
                .findFirst()
                .orElse(null);
    }
}
