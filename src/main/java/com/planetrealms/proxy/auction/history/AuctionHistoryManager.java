package com.planetrealms.proxy.auction.history;

import com.google.common.cache.CacheBuilder;
import com.planetrealms.commons.mongo.MongoDataMapManager;
import com.planetrealms.morphia.Datastore;
import com.planetrealms.morphia.query.filters.Filters;
import com.planetrealms.protocol.auction.ProtocolAuctionHistoryItem;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.event.auction.DownstreamAuctionHistoryRemoveEvent;
import com.planetrealms.protocol.event.auction.DownstreamAuctionHistoryUpsertEvent;
import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.ProtocolEventBusType;
import com.planetrealms.proxy.auction.AuctionHouseItem;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * Only the proxy reads or mutates the auction history MongoDB collection.
 */
@NotNullByDefault
public class AuctionHistoryManager extends MongoDataMapManager<UUID, AuctionHistoryItem> {

    public AuctionHistoryManager(Datastore datastore) {
        super(CacheBuilder.newBuilder().build(), datastore, AuctionHistoryItem.class, uuid -> uuid);
    }

    @Override
    public void scheduleSaving(Runnable saveAction) {
        // Every change is persisted explicitly.
    }

    public void startExpiryTask() {
        INSTANCE.getServer().getScheduler()
                .buildTask(INSTANCE, this::expireHistory)
                .repeat(5L, TimeUnit.MINUTES)
                .schedule();
    }

    @Override
    public boolean saveAction() {
        throw new UnsupportedOperationException("Auction history is saved per operation.");
    }

    public boolean createHistory(AuctionHouseItem item, UUID buyerId) {
        final AuctionHistoryItem history = AuctionHistoryItem.fromSale(item, buyerId);
        if (!this.saveValue(history))
            return false;

        this.addToCache(history.getAuctionId(), history);
        try {
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                    .post(new DownstreamAuctionHistoryUpsertEvent(history.toProtocol()));
        } catch (Exception ex) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.AUCTION_HOUSE,
                    "Unable to broadcast history addition " + history.getAuctionId() + " (resync on startup)",
                    ex
            );
        }
        return true;
    }

    @Unmodifiable
    public List<ProtocolAuctionHistoryItem> snapshot() {
        return this.getValues().stream()
                .map(AuctionHistoryItem::toProtocol)
                .toList();
    }

    private void expireHistory() {
        final long cutoff = System.currentTimeMillis() - PRConfig.AuctionHouse.KEEP_HISTORY_TIME.get();
        for (AuctionHistoryItem item : this.getValues()) {
            if (item.getSoldTimestamp() > cutoff)
                continue;

            try {
                final var result = this.getDatastore().find(this.getEntityClass())
                        .filter(
                                Filters.eq("_id", item.getAuctionId()),
                                Filters.lte("soldTimestamp", cutoff)
                        )
                        .delete();

                if (result.getDeletedCount() != 1)
                    continue;

                this.removeFromCache(item.getAuctionId());
                try {
                    INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                            .post(new DownstreamAuctionHistoryRemoveEvent(item.getAuctionId()));
                } catch (Exception ex) {
                    DEBUG_LOGGER.error(
                            DebugSourceImpl.AUCTION_HOUSE,
                            "Unable to broadcast history removal " + item.getAuctionId(),
                            ex
                    );
                }
            } catch (Exception ex) {
                DEBUG_LOGGER.error(
                        DebugSourceImpl.AUCTION_HOUSE,
                        "Unable to expire auction history " + item.getAuctionId(),
                        ex
                );
            }
        }
    }

    @Override
    protected UUID extractKeyFromValue(AuctionHistoryItem value) {
        return value.getAuctionId();
    }
}
