package com.planetrealms.proxy.player;

import com.google.common.cache.CacheBuilder;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import com.planetrealms.commons.mongo.MongoDataMapManager;
import com.planetrealms.morphia.Datastore;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.event.player.connection.DownstreamPlayerDisconnectEvent;
import com.planetrealms.protocol.event.player.connection.DownstreamPlayerUnloadRequestEvent;
import com.planetrealms.proxy.ProtocolEventBusType;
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
    private final @NotNull GameServerManager gameServerManager;

    public PRProxyPlayerManager(@NotNull Datastore datastore, @NotNull GameServerManager gameServerManager) {
        super(
                CacheBuilder.newBuilder().build(),
                datastore,
                PRProxyPlayer.class,
                uuid -> uuid // UUID is already the Morphia @Id
        );
        this.gameServerManager = gameServerManager;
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

    public void sendDisconnectEvent(@NotNull Player player) {
        if (this.getFromCache(player) == null) return;

        final UUID playerId = player.getUniqueId();
        final Optional<ServerConnection> currentServer = player.getCurrentServer();
        // FIXME add a print?? and maybe remove from cache here as well??
        if (currentServer.isEmpty()) {
            this.unloadPlayer(playerId, null, null);
            return; // no server found, probably crashed or closed
        }

        final String serverName = currentServer.get().getServerInfo().getName();
        final GameServer gameServer = gameServerManager.get(serverName);
        // only game server load player data in any way. Other servers won't even have the tools to answer the request, so we don't want to send it to them.
        if (gameServer != null) {
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                    .postToServerAndWaitForResponse(
                            new DownstreamPlayerUnloadRequestEvent(playerId, false),
                            currentServer.get().getServerInfo().getName()
                    )
                    .thenAccept(response -> this.unloadPlayer(playerId, gameServer, response.getLastPlanetId()))
                    .exceptionally(ex -> {
                        DEBUG_LOGGER.error(
                                DebugSourceImpl.PROTOCOL_EVENTS,
                                "An error occurred while unloading player: " + ex);
                        return null;
                    });
        }

        INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).post(new DownstreamPlayerDisconnectEvent(playerId, player.getUsername()));
    }

    public void setPlayerPlanetId(@NotNull UUID playerId, @Nullable UUID planetId) {
        System.out.println("Changing planet ID for " + playerId + " to " + planetId);

        final PRProxyPlayer PRPlayer = this.getFromCache(playerId);
        PRPlayer.setPlanetId(planetId);
    }

    /**
     * This unloads the player from the cache, and also sets their last server type.
     *
     * @param playerId      Player ID to unload
     * @param gameServer Server that they disconnected from, can be null if they were not connected to any server
     */
    public void unloadPlayer(@NotNull UUID playerId, @Nullable GameServer gameServer, @Nullable UUID lastPlanetId) {
        final PRProxyPlayer PRPlayer = this.getFromCache(playerId);

        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_DATA,
                "Unloading player " + playerId + " from cache. Last server: " + (gameServer != null ? gameServer.getServerId() : "null") + ", last planet: " + lastPlanetId
        );

        if (gameServer != null) {
            PRPlayer.setLastServerType(gameServer.getServerType());
            PRPlayer.setLastPlanetId(lastPlanetId);
        }

        this.removeFromCache(playerId);
        this.saveValue(PRPlayer);
        
        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_DATA,
                "Player " + playerId + " unloaded from cache and saved to database."
        );
    }
}