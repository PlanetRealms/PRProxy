package com.planetrealms.proxy.server.downstream;

import com.planetrealms.protocol.event.server.UpstreamServerPingResponseEvent;
import com.velocitypowered.api.scheduler.ScheduledTask;
import com.planetrealms.commons.data.DataMapManager;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.event.server.DownstreamServerPingEvent;
import com.planetrealms.proxy.PRConfig.KeepAlive;
import com.planetrealms.proxy.ProtocolEventBusType;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.*;
import java.util.stream.Collectors;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * This class holds CompletableFutures for backend pinging.
 *
 * <p>When a ping is sent, all active servers from {@link GameServerManager} are loaded with
 * a CompletableFuture into the data map manager of this class.</p>
 *
 * <p>A server must reply within the (configurable) time to be considered active.
 * If a server doesn't reply within the time, it is removed from the server manager.</p>
 *
 * <p>A backend server needs to send a {@link UpstreamServerPingResponseEvent} as a reply.
 * When the proxy receives that event, it'll mark the CompletableFuture as complete with the value set to true.</p>
 *
 * <p>When all ping responses have been received, or time out, the task created
 * by the ping is canceled, whichever happens first.</p>
 */
@RequiredArgsConstructor
public class GameServerPingManager extends DataMapManager<String, CompletableFuture<Boolean>> {
    private final @NotNull GameServerManager gameServerManager;

    public void startTask() {
        INSTANCE.getServer().getScheduler()
                .buildTask(INSTANCE, this::sendPing)
                .repeat(KeepAlive.INTERVAL.get(), TimeUnit.MILLISECONDS)
                .schedule();
    }

    /**
     * Sends a ping to the backend servers.
     * This method creates a new task with a delay set to the timeout time, to determine if a server has timed out.
     * If all servers respond before this time is up, the task will be canceled early.
     */
    public void sendPing() {
        final Map<String, CompletableFuture<Boolean>> round = gameServerManager.getKeys().stream()
                .collect(Collectors.toMap(
                        serverId -> serverId,
                        _ -> new CompletableFuture<>()
                ));

        if (round.isEmpty()) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SERVER_CONNECTION,
                    "Skipping backend ping: no registered servers"
            );
            return;
        }

        this.set(round);
        DEBUG_LOGGER.debug(
                DebugSourceImpl.SERVER_CONNECTION,
                "Pinging backend servers: " + round.keySet()
        );

        round.forEach((serverId, future) -> future.thenAccept(result -> {
            if (result) {
                gameServerManager.updateByKey(serverId, GameServerIndexes.SERVER_STATUS_INDEX, GameServerStatus.AVAILABLE);
                DEBUG_LOGGER.debug(
                        DebugSourceImpl.SERVER_CONNECTION,
                        "Backend " + serverId + " answered in time; keeping metadata and marking it available"
                );
            } else {
                gameServerManager.updateByKey(serverId, GameServerIndexes.SERVER_STATUS_INDEX, GameServerStatus.UNAVAILABLE);
                DEBUG_LOGGER.warn(
                        DebugSourceImpl.SERVER_CONNECTION,
                        "Backend " + serverId
                                + " did not answer in time; keeping metadata but marking it unavailable"
                );
            }
        }));

        INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                .post(new DownstreamServerPingEvent());

        final CompletableFuture<Void> all = CompletableFuture.allOf(
                round.values().toArray(CompletableFuture[]::new)
        );

        final int timeout = KeepAlive.TIMEOUT.get();
        final ScheduledTask timeoutTask = INSTANCE.getServer().getScheduler()
                .buildTask(INSTANCE, () -> round.forEach((serverId, future) -> {
                    if (!future.isDone()) {
                        DEBUG_LOGGER.warn(
                                DebugSourceImpl.SERVER_CONNECTION,
                                "Backend " + serverId
                                        + " did not answer in time; keeping metadata but marking it unavailable"
                        );
                        gameServerManager.updateByKey(serverId, GameServerIndexes.SERVER_STATUS_INDEX, GameServerStatus.UNAVAILABLE);
                        future.complete(false);
                    }
                }))
                .delay(timeout, TimeUnit.MILLISECONDS)
                .schedule();

        all.whenComplete((ignored, _) -> timeoutTask.cancel());
    }

    /**
     * This method is used for the {@link UpstreamServerPingResponseEvent} listener.
     *
     * @param serverId The ID of the server that responded to the ping.
     * @implNote Internal method - do not use!
     */
    public void onResponse(@NotNull String serverId) {
        final CompletableFuture<Boolean> future = this.getAndRemove(serverId);
        if (future == null) {
            DEBUG_LOGGER.warn(
                    DebugSourceImpl.SERVER_CONNECTION,
                    "Ignoring late ping response from " + serverId
            );
            return;
        }
        DEBUG_LOGGER.debug(
                DebugSourceImpl.SERVER_CONNECTION,
                "Received ping response from " + serverId
        );
        future.complete(true);
    }
}