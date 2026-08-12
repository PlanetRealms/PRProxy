package com.planetrealms.proxy.connection;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.scheduler.ScheduledTask;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.PRConfig.SocialBalance;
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
                .buildTask(INSTANCE, task -> requestRelease("periodic capacity check"))
                .repeat(3, TimeUnit.SECONDS)
                .schedule();
    }

    public void requestRelease(@NotNull String reason) {
        if (!scheduled.compareAndSet(false, true)) return;

        INSTANCE.getServer().getScheduler()
                .buildTask(INSTANCE, task -> {
                    try {
                        releaseAvailablePlayers();
                    } finally {
                        scheduled.set(false);
                    }
                })
                .schedule();
    }

    private void releaseAvailablePlayers() {
        while (networkHasCapacity()) {
            Optional<QueuedPlayer> next = queue.peekAny();
            if (next.isEmpty()) return;

            QueuedPlayer entry = next.get();
            Player online = INSTANCE.getServer()
                    .getPlayer(entry.playerId())
                    .orElse(null);

            if (online == null) {
                queue.remove(entry.playerId());
                continue;
            }

            PRProxyPlayer proxyPlayer = INSTANCE.getProxyPlayerManager()
                    .getFromCache(entry.playerId());

            if (proxyPlayer == null) {
                queue.remove(entry.playerId());
                continue;
            }

            Optional<RegisteredServer> target = backend.findBestInitialServer(
                    proxyPlayer,
                    entry.targetType()
            );

            if (target.isEmpty()) {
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

            online.createConnectionRequest(selected)
                    .connectWithIndication()
                    .thenAccept(success -> {
                        if (success) {
                            queue.remove(entry.playerId());
                        } else {
                            updateStatus(online, entry);
                        }
                    })
                    .exceptionally(error -> {
                        DEBUG_LOGGER.error(
                                DebugSourceImpl.QUEUE,
                                "Failed to release queued player " + entry.playerId(),
                                error
                        );
                        updateStatus(online, entry);
                        return null;
                    });

            // Do not start another connection until the next capacity tick.
            return;
        }
    }

    private boolean networkHasCapacity() {
        return backend.getActiveNetworkPlayerCount() < SocialBalance.SOFT_CAP.get();
    }

    private void updateStatus(
            @NotNull Player player,
            @NotNull QueuedPlayer entry
    ) {
        statusRenderer.update(
                player,
                entry,
                queue.position(entry.playerId(), entry.targetType()),
                QueueStatus.WAITING_FOR_CAPACITY
        );
    }
}