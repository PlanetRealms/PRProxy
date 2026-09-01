package com.planetrealms.proxy.connection.queue;

import com.planetrealms.proxy.player.PRProxyPlayerManager;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.BackendServerManager;
import com.velocitypowered.api.scheduler.Scheduler;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

@RequiredArgsConstructor
public class QueueReleaseTask {
    private final ServerQueue queue;
    private final Scheduler scheduler = INSTANCE.getServer().getScheduler();
    private final PRProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();
    private final BackendServerManager backend = INSTANCE.getBackendServerManager();
    private final AtomicBoolean scheduled = new AtomicBoolean();

    public void start() {
        scheduler.buildTask(
                        INSTANCE,
                        _ -> this.requestRelease("periodic social-server capacity check")
                )
                .repeat(3, TimeUnit.SECONDS)
                .schedule();
    }

    public void requestRelease(@NotNull String reason) {
        if (!scheduled.compareAndSet(false, true))
            return;

        DEBUG_LOGGER.info(
                DebugSourceImpl.QUEUE,
                "Queue release requested: " + reason
        );

        scheduler.buildTask(INSTANCE, _ -> {
                    try {
                        this.releaseNextPlayer();
                    } finally {
                        scheduled.set(false);
                    }
                })
                .schedule();
    }

    private void releaseNextPlayer() {
        final QueuedPlayer next = queue.next();

        if (next == null) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.QUEUE,
                    "Queue is empty; no player to release"
            );
            return;
        }

        final Player online = INSTANCE.getServer()
                .getPlayer(next.playerId())
                .orElse(null);

        if (online == null) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.QUEUE,
                    "Removing offline queued player "
                            + next.playerId()
            );

            queue.remove(next.playerId());

            // Continue in case another queued player is available.
            this.releaseNextPlayer();
            return;
        }

        final PRProxyPlayer proxyPlayer = playerManager.getFromCache(next.playerId());

        if (proxyPlayer == null) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.QUEUE,
                    "Removing queued player without proxy data "
                            + next.playerId()
            );

            queue.remove(next.playerId());

            // Continue in case another queued player is available.
            this.releaseNextPlayer();
            return;
        }

        final RegisteredServer targetServer = backend.findBestInitialServer(
                proxyPlayer,
                next.targetType()
        );

        if (targetServer == null) {
            DEBUG_LOGGER.debug(
                    DebugSourceImpl.QUEUE,
                    "No social server below soft-cap for queued player "
                            + next.playerId()
                            + ", target type="
                            + next.targetType()
                            + "; player remains queued"
            );

            this.updateStatus(online, next);
            return;
        }

        DEBUG_LOGGER.info(
                DebugSourceImpl.QUEUE,
                "Releasing queued player "
                        + next.playerId()
                        + " to "
                        + targetServer.getServerInfo().getName()
        );

        QueueStatusNotifier.update(
                online,
                next,
                queue.position(
                        next.playerId()
                )
        );

        /*
         * Release only one player per task execution.
         *
         * The connection is asynchronous. Waiting for the next scheduled
         * release prevents several queued players from being assigned based
         * on stale player-count data at the same time.
         */
        online.createConnectionRequest(targetServer)
                .connectWithIndication()
                .thenAccept(success -> {
                    if (success) {
                        queue.remove(next.playerId());

                        DEBUG_LOGGER.info(
                                DebugSourceImpl.QUEUE,
                                "Successfully released queued player "
                                        + next.playerId()
                        );
                    } else {
                        this.updateStatus(online, next);
                    }
                })
                .exceptionally(error -> {
                    DEBUG_LOGGER.error(
                            DebugSourceImpl.QUEUE,
                            "Failed to release queued player "
                                    + next.playerId(),
                            error
                    );

                    this.updateStatus(online, next);
                    return null;
                });
    }

    private void updateStatus(
            @NotNull Player player,
            @NotNull QueuedPlayer entry
    ) {
        QueueStatusNotifier.update(
                player,
                entry,
                queue.position(entry.playerId())
        );
    }
}