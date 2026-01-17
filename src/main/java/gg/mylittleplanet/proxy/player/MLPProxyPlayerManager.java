package gg.mylittleplanet.proxy.player;

import com.google.common.cache.CacheBuilder;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.scheduler.ScheduledTask;
import gg.mylittleplanet.commons.mongo.MongoDataMapManager;
import gg.mylittleplanet.morphia.Datastore;
import gg.mylittleplanet.protocol.event.player.connection.DownstreamPlayerDisconnectEvent;
import gg.mylittleplanet.protocol.event.player.connection.UpstreamPlayerDisconnectHandledEvent;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import gg.mylittleplanet.proxy.core.ProtocolEventBusType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

/**
 * MongoDB-backed manager for MLPProxyPlayer entities using Morphia.
 */
public class MLPProxyPlayerManager extends MongoDataMapManager<UUID, MLPProxyPlayer> {
    private final Map<UUID, CompletableFuture<UpstreamPlayerDisconnectHandledEvent>> waitingForDisconnect = new HashMap<>();

    public MLPProxyPlayerManager(@NotNull Datastore datastore) {
        super(
                CacheBuilder.newBuilder().build(),
                datastore,
                MLPProxyPlayer.class,
                uuid -> uuid // UUID is already the Morphia @Id
        );
    }

    @Override
    protected @NotNull UUID extractKeyFromValue(@NotNull MLPProxyPlayer value) {
        return value.getPlayerId();
    }

    @Override
    public void scheduleSaving(@NotNull Runnable saveAction) {
        INSTANCE.getProxy().getScheduler().buildTask(INSTANCE, () ->
                        this.getValues().forEach(this::saveValue)
                )
                .delay(30, TimeUnit.SECONDS)
                .repeat(30, TimeUnit.SECONDS)
                .schedule();
    }

    public MLPProxyPlayer getFromCache(@NotNull Player player) {
        return this.getFromCache(player.getUniqueId());
    }

    public void sendDisconnectEvent(@NotNull Player player) {
        if (this.getFromCache(player) == null) return;

        final UUID playerId = player.getUniqueId();
        INSTANCE.getRedirectedPlayerManager().remove(playerId);
        final var currentServerOpt = player.getCurrentServer();
        // FIXME not sure if this is correct and should be there?
        if (currentServerOpt.isEmpty()) {
            this.removeFromCache(playerId);
            return;
        }

        INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).post(new DownstreamPlayerDisconnectEvent(playerId, player.getUsername()));

        final Optional<ServerConnection> currentServer = player.getCurrentServer();
		// FIXME add a print??
        if (currentServer.isEmpty()) return; // no server found, probably crashed or closed

        final String serverName = currentServer.get().getServerInfo().getName();
        final CompletableFuture<UpstreamPlayerDisconnectHandledEvent> completableFuture = new CompletableFuture<>();
        completableFuture.thenAccept(event -> {
            final UUID lastPlanetId = event.getLastPlanetId();

            this.unloadPlayer(playerId, serverName, lastPlanetId);
        });

        this.waitingForDisconnect.put(player.getUniqueId(), completableFuture);

        final ScheduledTask scheduledTask = INSTANCE.getProxy().getScheduler().buildTask(INSTANCE, () -> {
                    if (completableFuture.isDone()) return;

                    this.unloadPlayer(playerId, serverName, null);
                })
                .delay(5000L, TimeUnit.MILLISECONDS)
                .schedule();

        completableFuture.whenComplete((event, throwable) -> scheduledTask.cancel());
    }

    public void handleDisconnectEvent(@NotNull UpstreamPlayerDisconnectHandledEvent event) {
        final UUID playerId = event.getPlayerId();
        final CompletableFuture<UpstreamPlayerDisconnectHandledEvent> completableFuture = this.waitingForDisconnect.remove(playerId);

        if (completableFuture == null) return;

        completableFuture.complete(event);
    }

    public void setPlayerPlanetId(@NotNull UUID playerId, @Nullable UUID planetId) {
        System.out.println("Changing planet ID for " + playerId + " to " + planetId);

        final MLPProxyPlayer mlpPlayer = this.getFromCache(playerId);
        mlpPlayer.setPlanetId(planetId);
    }

    /**
     * This unloads the player from the cache, and also sets their last server type.
     * @param playerId Player ID to unload
     * @param serverName Server name that they disconnected from
     */
    public void unloadPlayer(@NotNull UUID playerId, @NotNull String serverName, @Nullable UUID lastPlanetId) {
        final MLPProxyPlayer mlpPlayer = this.getFromCache(playerId);

        System.out.println("Unloading player " + playerId);

        final ProtocolServerType serverType = INSTANCE.getBackendServerManager().get(serverName).serverType();

        System.out.println(mlpPlayer);

        mlpPlayer.setLastServerType(serverType);
        mlpPlayer.setLastPlanetId(lastPlanetId);

        this.removeFromCache(playerId);
        this.saveValue(mlpPlayer);
    }
}