package com.planetrealms.proxy.player;

import com.google.common.cache.CacheBuilder;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.velocitypowered.api.proxy.Player;
import com.planetrealms.commons.mongo.MongoDataMapManager;
import com.planetrealms.morphia.Datastore;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.TimeUnit;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * MongoDB-backed manager for PRProxyPlayer entities using Morphia.
 */
public class PRProxyPlayerManager extends MongoDataMapManager<UUID, PRProxyPlayer> {

    public PRProxyPlayerManager(@NotNull Datastore datastore) {
        super(
                CacheBuilder.newBuilder().build(),
                datastore,
                PRProxyPlayer.class,
                uuid -> uuid // UUID is already the Morphia @Id
        );
    }

    @Override
    protected @NotNull UUID extractKeyFromValue(@NotNull PRProxyPlayer value) {
        return value.getPlayerId();
    }

    @Override
    public void scheduleSaving(@NotNull Runnable saveAction) {
        INSTANCE.getServer().getScheduler().buildTask(INSTANCE, () ->
                        this.getValues().forEach(this::saveValue)
                )
                .delay(30, TimeUnit.SECONDS)
                .repeat(30, TimeUnit.SECONDS)
                .schedule();
    }

    public PRProxyPlayer getFromCache(@NotNull Player player) {
        return this.getFromCache(player.getUniqueId());
    }

    public void setPlayerPlanetId(@NotNull UUID playerId, @Nullable UUID planetId) {
        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_DATA,
                "Setting planet ID for player " + playerId + " to " + planetId
        );
        final PRProxyPlayer prPlayer = this.getFromCache(playerId);
        prPlayer.setPlanetId(planetId);
    }

    /**
     * This unloads the player from the cache, and also sets their last server type.
     *
     * @param playerId   Player ID to unload
     * @param gameServer Server that they disconnected from, can be null if they were not connected to any server
     */
    public void unloadPlayer(@NotNull UUID playerId, @Nullable GameServer gameServer, @Nullable UUID lastPlanetId) {
        final PRProxyPlayer prPlayer = this.getFromCache(playerId);

        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_DATA,
                "Unloading player " + playerId + " from cache. Last server: " + (gameServer != null ? gameServer.getServerId() : "null") + ", last planet: " + lastPlanetId
        );

        if (gameServer != null) {
            prPlayer.setLastServerType(gameServer.getServerType());
            prPlayer.setLastPlanetId(lastPlanetId);
        }

        this.removeFromCache(playerId);
        this.saveValue(prPlayer);

        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_DATA,
                "Player " + playerId + " unloaded from cache and saved to database."
        );
    }
}