package com.planetrealms.proxy.connection.queue;

import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.proxy.server.downstream.GameServerType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

@RequiredArgsConstructor
public class ServerQueue {
    private static final Comparator<QueuedPlayer> ORDER = Comparator
            .comparingInt(QueuedPlayer::priority)
            .reversed()
            .thenComparingLong(QueuedPlayer::queuedAt)
            .thenComparing(QueuedPlayer::playerId);

    private final List<QueuedPlayer> queue = new ArrayList<>();
    private final QueueReleaseTask releaseTask = new QueueReleaseTask(this);
    
    @Getter
    private final @NotNull GameServerType serverType;

    public void start() {
        releaseTask.start();
    }

    public void add(@NotNull QueuedPlayer player) {
        // FIXME also an issue!
        if (player.priority() == -1) {
            DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                    "Player " + player.playerId()
                            + " bypassed the queue for " + serverType.name());
            return;
        }

        queue.removeIf(entry -> entry.playerId().equals(player.playerId()));
        queue.add(player);
        queue.sort(ORDER);

        DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                "Queued player " + player.playerId()
                        + " for " + serverType.name()
                        + " with priority " + player.priority()
                        + ", position " + position(player.playerId()));
    }

    public void remove(@NotNull UUID playerId) {
        queue.removeIf(entry -> entry.playerId().equals(playerId));
    }

    public int position(@NotNull UUID playerId) {
        for (int index = 0; index < queue.size(); index++) {
            if (queue.get(index).playerId().equals(playerId)) {
                return index + 1;
            }
        }

        return -1;
    }

    public @Nullable QueuedPlayer next() {
        return queue.isEmpty() ? null : queue.getFirst();
    }
}