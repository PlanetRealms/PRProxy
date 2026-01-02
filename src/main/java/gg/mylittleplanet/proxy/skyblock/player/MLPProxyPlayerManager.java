package gg.mylittleplanet.proxy.skyblock.player;

import com.google.common.cache.CacheBuilder;
import com.velocitypowered.api.proxy.Player;
import gg.mylittleplanet.commons.mongo.MongoDataMapManager;
import gg.mylittleplanet.morphia.Datastore;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerType;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.TimeUnit;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

/**
 * MongoDB-backed manager for MLPChatPlayer entities using Morphia.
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

    public MLPProxyPlayer get(@NotNull Player player) {
        return this.getFromCache(player.getUniqueId());
    }

    /**
     * This unloads the player from the cache, and also sets their last server type.
     * @param player Player to unload
     */
    public void unloadPlayer(@NotNull Player player) {
        final UUID playerId = player.getUniqueId();
        final MLPProxyPlayer mlpPlayer = this.getFromCache(playerId);

        player.getCurrentServer().ifPresent(serverConnection -> {
            final String serverName = serverConnection.getServer().getServerInfo().getName();
            final ProxyServerType serverType = INSTANCE.getProxyServerManager().get(serverName).serverType();

            mlpPlayer.setLastServerType(serverType);
            this.removeFromCache(playerId);
            this.saveValue(mlpPlayer);
        });
    }
}