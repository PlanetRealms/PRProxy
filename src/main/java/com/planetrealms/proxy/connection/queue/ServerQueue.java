package com.planetrealms.proxy.connection.queue;

import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

public class ServerQueue {
    private final Map<ProtocolServerType, List<QueuedPlayer>> queues = new ConcurrentHashMap<>();

    public void add(@NotNull QueuedPlayer player) {
        if (player.priority() == -1) {
            DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                    "Player " + player.playerId() + " bypassed the queue for " + player.targetType());
            return;
        }
        final List<QueuedPlayer> queue = queues.computeIfAbsent(player.targetType(), ignored -> new ArrayList<>());
        synchronized (queue) {
            queue.removeIf(entry -> entry.playerId().equals(player.playerId()));
            queue.add(player);
            queue.sort(Comparator
                    .comparingInt(QueuedPlayer::priority).reversed()
                    .thenComparingLong(QueuedPlayer::queuedAt));
        }
        DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                "Queued player " + player.playerId() + " for " + player.targetType()
                        + " with priority " + player.priority() + ", position " + position(player.playerId(), player.targetType()));
    }

    public void remove(@NotNull UUID playerId) {
        queues.values().forEach(queue -> {
            synchronized (queue) {
                queue.removeIf(entry -> entry.playerId().equals(playerId));
            }
        });
    }

    public boolean contains(@NotNull UUID playerId) {
        return queues.values().stream().anyMatch(queue -> {
            synchronized (queue) {
                return queue.stream().anyMatch(entry -> entry.playerId().equals(playerId));
            }
        });
    }

    public int position(@NotNull UUID playerId, @NotNull ProtocolServerType type) {
        List<QueuedPlayer> queue = queues.get(type);
        if (queue == null) return -1;
        synchronized (queue) {
            for (int i = 0; i < queue.size(); i++)
                if (queue.get(i).playerId().equals(playerId)) return i + 1;
        }
        return -1;
    }

    public int position(@NotNull UUID playerId) {
        for (Map.Entry<ProtocolServerType, List<QueuedPlayer>> entry : queues.entrySet()) {
            List<QueuedPlayer> queue = entry.getValue();
            synchronized (queue) {
                for (int i = 0; i < queue.size(); i++) {
                    if (queue.get(i).playerId().equals(playerId)) {
                        return i + 1; // Return the position (1-based index)
                    }
                }
            }
        }
        return -1; // Player not found in any queue
    }

    public Optional<QueuedPlayer> peek(@NotNull ProtocolServerType type) {
        List<QueuedPlayer> queue = queues.get(type);
        if (queue == null) return Optional.empty();
        synchronized (queue) {
            return queue.isEmpty() ? Optional.empty() : Optional.of(queue.getFirst());
        }
    }

    public Optional<QueuedPlayer> peekAny() {
        return queues.values().stream()
                .flatMap(queue -> {
                    synchronized (queue) {
                        return List.copyOf(queue).stream();
                    }
                })
                .min(Comparator
                        .comparingInt(QueuedPlayer::priority)
                        .reversed()
                        .thenComparingLong(QueuedPlayer::queuedAt));
    }

    @Unmodifiable
    public List<QueuedPlayer> snapshot(@NotNull ProtocolServerType type) {
        List<QueuedPlayer> queue = queues.get(type);
        if (queue == null) return List.of();
        synchronized (queue) {
            return List.copyOf(queue);
        }
    }

    @Unmodifiable
    public Map<ProtocolServerType, List<QueuedPlayer>> snapshotAll() {
        Map<ProtocolServerType, List<QueuedPlayer>> snapshot = new HashMap<>();
        queues.forEach((type, queue) -> {
            synchronized (queue) {
                snapshot.put(type, List.copyOf(queue));
            }
        });
        return Collections.unmodifiableMap(snapshot);
    }
}