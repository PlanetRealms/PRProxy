package com.planetrealms.proxy.server;

import com.velocitypowered.api.scheduler.ScheduledTask;
import com.planetrealms.commons.data.DataMapManager;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.event.server.DownstreamServerPingEvent;
import com.planetrealms.proxy.PRConfig.KeepAlive;
import com.planetrealms.proxy.ProtocolEventBusType;
import com.planetrealms.proxy.connection.queue.QueueReleaseTask;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.*;
import java.util.stream.Collectors;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class BackendServerPingManager
        extends DataMapManager<String, CompletableFuture<Boolean>> {

    public void startTask() {
        INSTANCE.getServer().getScheduler()
                .buildTask(INSTANCE, this::sendPing)
                .repeat(KeepAlive.INTERVAL.get(), TimeUnit.MILLISECONDS)
                .schedule();
    }

    public void sendPing() {
        BackendServerManager backend = INSTANCE.getBackendServerManager();
        Map<String, CompletableFuture<Boolean>> round = backend.getKeys().stream()
                .collect(Collectors.toMap(
                        serverId -> serverId,
                        serverId -> new CompletableFuture<>()
                ));

        if (round.isEmpty()) {
            DEBUG_LOGGER.info(DebugSourceImpl.BACKEND_PING,
                    "Skipping backend ping: no registered servers");
            return;
        }

        set(round);
        DEBUG_LOGGER.info(DebugSourceImpl.BACKEND_PING,
                "Pinging backend servers: " + round.keySet());

        round.forEach((serverId, future) -> future.thenAccept(result -> {
            if (result) {
                boolean wasUnavailable = !backend.isAvailable(serverId);
                backend.markAvailable(serverId);
                if (wasUnavailable) {
                    QueueReleaseTask release = INSTANCE.getQueueReleaseTask();
                    if (release != null)
                        release.requestRelease("backend recovered: " + serverId);
                }
            } else {
                backend.markUnavailable(serverId);
                DEBUG_LOGGER.info(DebugSourceImpl.BACKEND_PING,
                        "Backend " + serverId
                                + " did not answer in time; keeping metadata but marking it unavailable");
            }
        }));

        INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                .post(new DownstreamServerPingEvent());

        CompletableFuture<Void> all = CompletableFuture.allOf(
                round.values().toArray(new CompletableFuture[0])
        );

        int timeout = KeepAlive.TIMEOUT.get();
        ScheduledTask timeoutTask = INSTANCE.getServer().getScheduler()
                .buildTask(INSTANCE, () -> round.forEach((serverId, future) -> {
                    if (!future.isDone()) {
                        DEBUG_LOGGER.info(DebugSourceImpl.BACKEND_PING,
                                "Ping timeout for " + serverId);
                        future.complete(false);
                    }
                }))
                .delay(timeout, TimeUnit.MILLISECONDS)
                .schedule();

        all.whenComplete((ignored, error) -> timeoutTask.cancel());
    }

    public void onResponse(@NotNull String serverId) {
        CompletableFuture<Boolean> future = getAndRemove(serverId);
        if (future == null) {
            DEBUG_LOGGER.info(DebugSourceImpl.BACKEND_PING,
                    "Ignoring late ping response from " + serverId);
            return;
        }
        DEBUG_LOGGER.info(DebugSourceImpl.BACKEND_PING,
                "Received ping response from " + serverId);
        future.complete(true);
    }
}