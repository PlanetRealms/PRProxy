package gg.mylittleplanet.proxy.skyblock.server;

import com.velocitypowered.api.scheduler.ScheduledTask;
import gg.mylittleplanet.commons.data.DataMapManager;
import gg.mylittleplanet.proxy.core.ProxyEventBusType;
import gg.mylittleplanet.proxy.logger.DebugSource;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyServerPingEvent;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;

import java.util.Map;
import java.util.concurrent.*;
import java.util.stream.Collectors;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;
import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

public class ProxyPingManager extends DataMapManager<String, CompletableFuture<Boolean>> {

    public void sendPing() {
        final Map<String, CompletableFuture<Boolean>> futures = INSTANCE.getProxyServerManager().getKeys()
                .stream()
                .collect(Collectors.toMap(
                        entry -> entry,
                        entry -> {
                            final CompletableFuture<Boolean> future = new CompletableFuture<>();

                            future.thenAccept(result -> {
                                if (!result) {
                                    DEBUG_LOGGER.warn(
                                            DebugSource.BACKEND_PING,
                                            entry + " has not responded to a ping event within the allocated timeout. " +
                                                    "Removing from active servers."
                                    );
                                    INSTANCE.getProxyServerManager().remove(entry);
                                }
                            });

                            return future;
                        }
                ));

        this.set(futures);

        INSTANCE.getBus(ProxyEventBusType.SKYBLOCK).post(new ProxyServerPingEvent());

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

    public void onResponse(@NotNull String server) {
        final CompletableFuture<Boolean> future = this.getAndRemove(server);
        if (future == null) return;

        future.complete(true);
    }
}
