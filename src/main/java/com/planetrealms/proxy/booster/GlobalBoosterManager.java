package com.planetrealms.proxy.booster;

import com.google.common.cache.CacheBuilder;
import com.planetrealms.commons.mongo.MongoDataMapManager;
import com.planetrealms.morphia.Datastore;
import com.planetrealms.morphia.query.filters.Filters;
import com.planetrealms.protocol.booster.ProtocolBooster;
import com.planetrealms.protocol.event.booster.DownstreamGlobalBoosterRemoveEvent;
import com.planetrealms.protocol.event.booster.DownstreamGlobalBoosterUpsertEvent;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.proxy.ProtocolEventBusType;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;
import java.util.UUID;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * Single writer for network-wide boosters. Backend servers only hold synchronized caches.
 */
@NotNullByDefault
public class GlobalBoosterManager extends MongoDataMapManager<UUID, GlobalBooster> {

    public GlobalBoosterManager(Datastore datastore) {
        super(CacheBuilder.newBuilder().build(), datastore, GlobalBooster.class, uuid -> uuid);
    }

    @Override
    public void scheduleSaving(Runnable saveAction) {
        // All changes are persisted synchronously by the proxy.
    }

    public void startExpiryTask() {
        INSTANCE.getServer().getScheduler()
                .buildTask(INSTANCE, this::expireBoosters)
                .repeat(30L, java.util.concurrent.TimeUnit.SECONDS)
                .schedule();
    }

    @Override
    public boolean saveAction() {
        throw new UnsupportedOperationException("Global boosters are persisted individually.");
    }

    @Unmodifiable
    public List<ProtocolBooster> snapshot() {
        return this.getValues().stream()
                .map(GlobalBooster::toProtocol)
                .toList();
    }

    public boolean addBooster(ProtocolBooster data) {
        if (!Float.isFinite(data.getMultiplier()) || data.getMultiplier() <= 0
                || data.getStartTime() < 0 || (data.getExpireTime() != -1 && data.getExpireTime() <= data.getStartTime()))
            return false;

        if (this.getDatastore().find(this.getEntityClass())
                .filter(Filters.eq("_id", data.getUuid())).first() != null)
            return false;

        final GlobalBooster booster = GlobalBooster.fromProtocol(data);
        if (!this.saveValue(booster))
            return false;

        this.addToCache(data.getUuid(), booster);
        this.broadcastUpsert(data);
        return true;
    }

    public boolean removeBooster(UUID boosterId) {
        final var result = this.getDatastore().find(this.getEntityClass())
                .filter(Filters.eq("_id", boosterId))
                .delete();
        if (result.getDeletedCount() != 1)
            return false;

        this.removeFromCache(boosterId);
        this.broadcastRemove(boosterId);
        return true;
    }

    private void expireBoosters() {
        final long now = System.currentTimeMillis();
        for (GlobalBooster booster : this.getValues()) {
            if (booster.getExpireTime() == -1 || booster.getExpireTime() > now)
                continue;

            try {
                final var result = this.getDatastore().find(this.getEntityClass())
                        .filter(
                                Filters.eq("_id", booster.getUuid()),
                                Filters.ne("expireTime", -1L),
                                Filters.lte("expireTime", now)
                        )
                        .delete();
                if (result.getDeletedCount() != 1)
                    continue;

                this.removeFromCache(booster.getUuid());
                this.broadcastRemove(booster.getUuid());
            } catch (Exception ex) {
                DEBUG_LOGGER.error(DebugSourceImpl.BOOSTER,
                        "Failed to expire global booster " + booster.getUuid(), ex);
            }
        }
    }

    private void broadcastUpsert(ProtocolBooster booster) {
        try {
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).post(new DownstreamGlobalBoosterUpsertEvent(booster));
        } catch (Exception ex) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.BOOSTER,
                    "Failed to broadcast global booster addition " + booster.getUuid(), 
                    ex
            );
        }
    }

    private void broadcastRemove(UUID boosterId) {
        try {
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).post(new DownstreamGlobalBoosterRemoveEvent(boosterId));
        } catch (Exception ex) {
            DEBUG_LOGGER.error(DebugSourceImpl.BOOSTER,
                    "Failed to broadcast global booster removal " + boosterId, ex);
        }
    }

    @Override
    protected UUID extractKeyFromValue(GlobalBooster value) {
        return value.getUuid();
    }
}
