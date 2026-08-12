package com.planetrealms.proxy.connection;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.scheduler.ScheduledTask;
import com.planetrealms.protocol.DebugSourceImpl;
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
    private final BackendServerManager backend =
            INSTANCE.getBackendServerManager();

    private final QueueStatusRenderer statusRenderer =
            new QueueStatusRenderer();

    private final AtomicBoolean scheduled =
            new AtomicBoolean();

    private ScheduledTask safetyTask;

    public QueueReleaseTask(@NotNull ServerQueue queue) {
        this.queue = queue;
    }

    public void start() {
        this.safetyTask = INSTANCE.getServer()
                .getScheduler()
                .buildTask(
                        INSTANCE,
                        task -> requestRelease(
                                "periodic social-server capacity check"
                        )
                )
                .repeat(3, TimeUnit.SECONDS)
                .schedule();
    }

    public void requestRelease(@NotNull String reason) {
        if (!scheduled.compareAndSet(false, true)) {
            return;
        }

        DEBUG_LOGGER.info(
                DebugSourceImpl.QUEUE,
                "Queue release requested: " + reason
        );

        INSTANCE.getServer()
                .getScheduler()
                .buildTask(INSTANCE, task -> {
                    try {
                        releaseNextPlayer();
                    } finally {
                        scheduled.set(false);
                    }
                })
                .schedule();
    }

    private void releaseNextPlayer() {
        Optional<QueuedPlayer> next = queue.peekAny();

        if (next.isEmpty()) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.QUEUE,
                    "Queue is empty; no player to release"
            );
            return;
        }

        QueuedPlayer entry = next.get();

        Player online = INSTANCE.getServer()
                .getPlayer(entry.playerId())
                .orElse(null);

        if (online == null) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.QUEUE,
                    "Removing offline queued player "
                            + entry.playerId()
            );

            queue.remove(entry.playerId());

            // Continue in case another queued player is available.
            releaseNextPlayer();
            return;
        }

        PRProxyPlayer proxyPlayer =
                INSTANCE.getProxyPlayerManager()
                        .getFromCache(entry.playerId());

        if (proxyPlayer == null) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.QUEUE,
                    "Removing queued player without proxy data "
                            + entry.playerId()
            );

            queue.remove(entry.playerId());

            // Continue in case another queued player is available.
            releaseNextPlayer();
            return;
        }

        /*
         * This is the important capacity check.
         *
         * findBestInitialServer(...) must only return a server whose own
         * player count is below SocialBalance.SOFT_CAP.
         *
         * It must return Optional.empty() when every eligible server for
         * this target type is at or above its soft-cap.
         */
        Optional<RegisteredServer> target =
                backend.findBestInitialServer(
                        proxyPlayer,
                        entry.targetType()
                );

        if (target.isEmpty()) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.QUEUE,
                    "No social server below soft-cap for queued player "
                            + entry.playerId()
                            + ", target type="
                            + entry.targetType()
                            + "; player remains queued"
            );

            updateStatus(online, entry);
            return;
        }

        RegisteredServer selected = target.get();

        DEBUG_LOGGER.info(
                DebugSourceImpl.QUEUE,
                "Releasing queued player "
                        + entry.playerId()
                        + " to "
                        + selected.getServerInfo().getName()
        );

        statusRenderer.update(
                online,
                entry,
                queue.position(
                        entry.playerId(),
                        entry.targetType()
                ),
                QueueStatus.CONNECTING
        );

        /*
         * Release only one player per task execution.
         *
         * The connection is asynchronous. Waiting for the next scheduled
         * release prevents several queued players from being assigned based
         * on stale player-count data at the same time.
         */
        online.createConnectionRequest(selected)
                .connectWithIndication()
                .thenAccept(success -> {
                    if (success) {
                        queue.remove(entry.playerId());

                        DEBUG_LOGGER.info(
                                DebugSourceImpl.QUEUE,
                                "Successfully released queued player "
                                        + entry.playerId()
                        );

                        /*
                         * The next periodic release check will evaluate the
                         * current server populations again.
                         */
                        return;
                    }

                    DEBUG_LOGGER.info(
                            DebugSourceImpl.QUEUE,
                            "Connection failed for queued player "
                                    + entry.playerId()
                                    + "; player remains queued"
                    );

                    updateStatus(online, entry);
                })
                .exceptionally(error -> {
                    DEBUG_LOGGER.error(
                            DebugSourceImpl.QUEUE,
                            "Failed to release queued player "
                                    + entry.playerId(),
                            error
                    );

                    updateStatus(online, entry);
                    return null;
                });
    }

    private void updateStatus(
            @NotNull Player player,
            @NotNull QueuedPlayer entry
    ) {
        int position = queue.position(
                entry.playerId(),
                entry.targetType()
        );

        statusRenderer.update(
                player,
                entry,
                position,
                QueueStatus.WAITING_FOR_CAPACITY
        );
    }
}