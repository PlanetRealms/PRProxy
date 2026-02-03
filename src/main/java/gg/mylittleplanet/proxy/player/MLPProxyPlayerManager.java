package gg.mylittleplanet.proxy.player;

import com.google.common.cache.CacheBuilder;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import gg.mylittleplanet.commons.mongo.MongoDataMapManager;
import gg.mylittleplanet.morphia.Datastore;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.protocol.event.player.connection.DownstreamPlayerDisconnectEvent;
import gg.mylittleplanet.protocol.event.player.connection.DownstreamPlayerUnloadRequestEvent;
import gg.mylittleplanet.protocol.event.player.connection.UpstreamPlayerUnloadedEvent;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import gg.mylittleplanet.proxy.ProtocolEventBusType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.TimeUnit;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;
import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

/**
 * MongoDB-backed manager for MLPProxyPlayer entities using Morphia.
 */
public class MLPProxyPlayerManager extends MongoDataMapManager<UUID, MLPProxyPlayer> {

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
        final Optional<ServerConnection> currentServer = player.getCurrentServer();
        // FIXME add a print?? and maybe remove from cache here as well??
        if (currentServer.isEmpty()) {
            this.unloadPlayer(playerId, null, null);
            return; // no server found, probably crashed or closed
        }

        final String serverName = currentServer.get().getServerInfo().getName();
        INSTANCE.getRpcManager()
                .call(
                        new DownstreamPlayerUnloadRequestEvent(playerId, false),
                        currentServer.get().getServerInfo().getName(),
                        UpstreamPlayerUnloadedEvent.class
                )
                        .thenAccept(response -> {
                            this.unloadPlayer(playerId, serverName, response.getLastPlanetId());
                        })
                .exceptionally(ex -> {
                    DEBUG_LOGGER.error(
                            DebugSourceImpl.PROTOCOL_EVENTS,
                            "An error occurred while unloading player: " + ex);
                    return null;
                });

        INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).post(new DownstreamPlayerDisconnectEvent(playerId, player.getUsername()));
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
    public void unloadPlayer(@NotNull UUID playerId, @Nullable String serverName, @Nullable UUID lastPlanetId) {
        final MLPProxyPlayer mlpPlayer = this.getFromCache(playerId);

        System.out.println("Unloading player " + playerId);

        if (serverName != null) {
            final ProtocolServerType serverType = INSTANCE.getBackendServerManager().get(serverName).serverType();

            System.out.println(mlpPlayer);

            mlpPlayer.setLastServerType(serverType);
            mlpPlayer.setLastPlanetId(lastPlanetId);
        }

        this.removeFromCache(playerId);
        this.saveValue(mlpPlayer);
    }
}