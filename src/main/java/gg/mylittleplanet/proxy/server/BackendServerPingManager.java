package gg.mylittleplanet.proxy.server;

import com.velocitypowered.api.scheduler.ScheduledTask;
import gg.mylittleplanet.commons.data.DataMapManager;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.protocol.event.server.DownstreamServerPingEvent;
import gg.mylittleplanet.protocol.event.server.UpstreamServerPingResponseEvent;
import gg.mylittleplanet.proxy.core.ProtocolEventBusType;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;

import java.util.Map;
import java.util.concurrent.*;
import java.util.stream.Collectors;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;
import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

/**
 * This class holds CompletableFutures for backend pinging.
 *
 * <p>When a ping is sent, all active servers from {@link BackendServerManager} are loaded with
 * a CompletableFuture into the data map manager of this class.</p>
 *
 * <p>A server must reply within the (configurable) time to be considered active.
 * If a server doesn't reply within the time, it is removed from the server manager.</p>
 *
 * <p>A backend server needs to send a {@link UpstreamServerPingResponseEvent} as a reply.
 * When the proxy receives that event, it'll mark the CompletableFuture as complete with the value set to true.</p>
 *
 * <p>When all ping responses have been received, or time out, the task created
 * by the ping is cancelled, whichever happens first.</p>
 */
public class BackendServerPingManager extends DataMapManager<String, CompletableFuture<Boolean>> {

    public void startTask() {
        INSTANCE.getProxy().getScheduler().buildTask(INSTANCE, this::sendPing)
                .repeat(INSTANCE.getConfig().node("keep-alive").node("interval").getLong(), TimeUnit.MILLISECONDS)
                .schedule();
    }

    /**
     * Sends a ping to the backend servers.
     * This method creates a new task with a delay set to the timeout time, to determine if a server has timed out.
     * If all servers respond before this time is up, the task will be cancelled early.
     */
    public void sendPing() {
        final BackendServerManager serverManager = INSTANCE.getBackendServerManager();
        final Map<String, CompletableFuture<Boolean>> futures = serverManager.getKeys()
                .stream()
                .collect(Collectors.toMap(
                        entry -> entry,
                        entry -> {
                            final CompletableFuture<Boolean> future = new CompletableFuture<>();

                            future.thenAccept(result -> {
                                if (!result) {
                                    DEBUG_LOGGER.warn(
                                            DebugSourceImpl.BACKEND_PING,
                                            entry + " has not responded to a ping event within the allocated timeout. " +
                                                    "Removing from active servers."
                                    );
                                    serverManager.remove(entry);
                                }
                            });

                            return future;
                        }
                ));

        this.set(futures);

        INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).post(new DownstreamServerPingEvent());

        final CompletableFuture<Void> allOf = CompletableFuture.allOf(
                this.getValues().toArray(new CompletableFuture[0])
        );

        final ConfigurationNode node = INSTANCE.getConfig().node("keep-alive");
        final long timeoutMillis = node.node("timeout").getLong();

        final ScheduledTask scheduledTask = INSTANCE.getProxy().getScheduler().buildTask(INSTANCE, () -> {
                    for (CompletableFuture<Boolean> future : this.getValues()) {
                        if (!future.isDone()) {
                            // Mark timeout
                            future.complete(false);
                        }
                    }
                })
                .delay(timeoutMillis, TimeUnit.MILLISECONDS)
                .schedule();

        // If everyone replies before timeout, cancel the timeout task
        allOf.whenComplete((v, ex) -> scheduledTask.cancel());
    }

    /**
     * This method is used for the {@link UpstreamServerPingResponseEvent} listener.
     * @param server Server that replied
     * @implNote Internal method - do not use!
     */
    public void onResponse(@NotNull String server) {
        final CompletableFuture<Boolean> future = this.getAndRemove(server);
        if (future == null) return;

        future.complete(true);
    }
}
