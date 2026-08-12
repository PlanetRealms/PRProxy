package com.planetrealms.proxy.connection;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.scheduler.ScheduledTask;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.BackendServerManager;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class QueueReleaseTask {
    private final ServerQueue queue;
    private final BackendServerManager backend = INSTANCE.getBackendServerManager();
    private final QueueStatusRenderer statusRenderer = new QueueStatusRenderer();
    private final AtomicBoolean scheduled = new AtomicBoolean();
    private ScheduledTask safetyTask;

    public QueueReleaseTask(@NotNull ServerQueue queue) {
        this.queue = queue;
    }

    public void start() {
        safetyTask = INSTANCE.getServer().getScheduler()
                .buildTask(INSTANCE, task -> requestRelease("periodic safety check"))
                .repeat(3, TimeUnit.SECONDS)
                .schedule();
    }

    public void requestRelease(@NotNull String reason) {
        if (!scheduled.compareAndSet(false, true)) return;
        DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                "Queue release requested: " + reason +
                        " snapshot: " + queue.snapshotAll()
        );
        INSTANCE.getServer().getScheduler().buildTask(INSTANCE, task -> {
            try {
                release(ProtocolServerType.LOBBY);
                release(ProtocolServerType.NETHER);
                release(ProtocolServerType.PLANETS);
            } finally {
                scheduled.set(false);
            }
        }).schedule();
    }

    private void release(@NotNull ProtocolServerType type) {
        while (true) {
            DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                    "Attempting to release next queued player for " + type);
            Optional<QueuedPlayer> next = queue.peek(type);
            if (next.isEmpty()) {
                DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                        "No queued players for " + type);
                return;
            }

            QueuedPlayer entry = next.get();
            Player online = INSTANCE.getServer().getPlayer(entry.playerId()).orElse(null);
            if (online == null) {
                queue.remove(entry.playerId());
                DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                        "Removed offline queued player " + entry.playerId());
                continue;
            }

            PRProxyPlayer proxyPlayer = INSTANCE.getProxyPlayerManager()
                    .getFromCache(entry.playerId());
            if (proxyPlayer == null) {
                queue.remove(entry.playerId());
                DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                        "Removed queued player without proxy data " + entry.playerId());
                continue;
            }

            Optional<RegisteredServer> target = backend.findBestServer(proxyPlayer, type);
            DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                    "Found target for " + entry.playerId()
                            + " to " + type + ": "
                            + target.map(s -> s.getServerInfo().getName()).orElse("none"));
            if (target.isEmpty()) {
                DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                        "No available backend servers for " + entry.playerId()
                                + " to " + type + "; player remains queued");
                updateStatus(online, entry);
                return;
            }

            RegisteredServer selected = target.get();
            statusRenderer.update(
                    online,
                    entry,
                    queue.position(entry.playerId(), entry.targetType()),
                    QueueStatus.CONNECTING
            );

            DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                    "Creating connection request for " + entry.playerId()
                            + " to " + type + " via " + selected.getServerInfo().getName());
            online.createConnectionRequest(selected).connectWithIndication()
                    .thenAccept(success -> {
                        System.out.println("RESULT = " + success);
                        if (success) {
                            queue.remove(entry.playerId());
                            DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                                    "Released player " + entry.playerId()
                                            + " from " + type + " queue");
                        } else {
                            DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                                    "Queue release failed for " + entry.playerId()
                                            + "; player remains queued");
                            statusRenderer.update(
                                    online,
                                    entry,
                                    queue.position(entry.playerId(), entry.targetType()),
                                    QueueStatus.WAITING_FOR_CAPACITY
                            );
                        }
                    })
                    .exceptionally(ex -> {
                        DEBUG_LOGGER.error(DebugSourceImpl.QUEUE,
                                "Queue release failed for " + entry.playerId()
                                        + "; player remains queued", ex);
                        statusRenderer.update(
                                online,
                                entry,
                                queue.position(entry.playerId(), entry.targetType()),
                                QueueStatus.WAITING_FOR_CAPACITY
                        );
                        return null;
                    });
            return;
        }
    }

    private void updateStatus(
            @NotNull Player player,
            @NotNull QueuedPlayer entry
    ) {
        DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                "Updating queue status for " + entry.playerId()
                        + " to " + entry.targetType()
                        + "; position=" + queue.position(entry.playerId(), entry.targetType()));
        int position = queue.position(entry.playerId(), entry.targetType());
        statusRenderer.update(
                player,
                entry,
                position,
                QueueStatus.WAITING_FOR_CAPACITY
        );
    }
}