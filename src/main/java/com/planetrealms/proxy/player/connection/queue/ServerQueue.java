package com.planetrealms.proxy.player.connection.queue;

import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.proxy.server.downstream.GameServerType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.*;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

@RequiredArgsConstructor
public class ServerQueue {
    private static final Comparator<QueuedPlayer> ORDER = Comparator
            .comparingInt(QueuedPlayer::priority)
            .reversed()
            .thenComparingLong(QueuedPlayer::queuedAt)
            .thenComparing(QueuedPlayer::playerId);

    private final TreeSet<QueuedPlayer> queue = new TreeSet<>(ORDER);
    private final Map<UUID, QueuedPlayer> lookup = new HashMap<>();

    private final QueueReleaseTask releaseTask = new QueueReleaseTask(this);
    private final QueuePosNotifyTask notifyTask = new QueuePosNotifyTask(this);

    @Getter
    private final @NotNull GameServerType serverType;

    public void start() {
        releaseTask.start();
        notifyTask.start();
    }

    public void add(@NotNull QueuedPlayer player) {
        // Remove existing entry for this player if present
        final QueuedPlayer existing = lookup.remove(player.playerId());
        if (existing != null) {
            queue.remove(existing);
        }

        queue.add(player);
        lookup.put(player.playerId(), player);

        DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                "Queued player " + player.playerId()
                        + " for " + serverType.name()
                        + " with priority " + player.priority()
                        + ", position " + position(player.playerId())
        );
    }

    public void remove(@NotNull UUID playerId) {
        final QueuedPlayer existing = lookup.remove(playerId);
        if (existing != null) {
            queue.remove(existing);
        }
    }

    public int position(@NotNull UUID playerId) {
        final QueuedPlayer target = lookup.get(playerId);
        if (target == null) {
            return -1;
        }

        int index = 0;
        for (QueuedPlayer entry : queue) {
            if (entry.equals(target)) {
                return index + 1;
            }
            index++;
        }

        // Fallback (should not happen if lookup and queue are consistent)
        return -1;
    }

    public @Nullable QueuedPlayer next() {
        return queue.isEmpty() ? null : queue.first();
    }

    /**
     * Returns all queued players in order (highest priority / longest waiting first).
     */
    @Unmodifiable
    public @NotNull List<@NotNull QueuedPlayer> getQueuedPlayers() {
        return List.copyOf(queue);
    }
}