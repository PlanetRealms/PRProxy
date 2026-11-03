package com.planetrealms.proxy.auction.history;

import com.google.common.cache.CacheBuilder;
import com.planetrealms.commons.mongo.MongoDataMapManager;
import com.planetrealms.morphia.Datastore;
import com.planetrealms.morphia.query.filters.Filters;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.event.auction.DownstreamAuctionHistoryRemoveEvent;
import com.planetrealms.protocol.event.auction.DownstreamAuctionHistoryUpsertEvent;
import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.ProtocolEventBusType;
import com.planetrealms.proxy.auction.AuctionHouseItem;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/** Only the proxy reads or mutates the auction history MongoDB collection. */
public class AuctionHistoryManager extends MongoDataMapManager<UUID, AuctionHistoryDocument> {

    public AuctionHistoryManager(@NotNull Datastore datastore) {
        super(CacheBuilder.newBuilder().build(), datastore, AuctionHistoryDocument.class, uuid -> uuid);
    }

    @Override
    public void scheduleSaving(@NotNull Runnable saveAction) {
        // Every change is persisted explicitly.
    }

    @Override
    public boolean saveAction() {
        throw new UnsupportedOperationException("Auction history is saved per operation.");
    }

    public boolean createHistory(@NotNull AuctionHouseItem item, @NotNull UUID buyerId) {
        final AuctionHistoryDocument history = AuctionHistoryDocument.fromProtocol(
                AuctionHistoryItem.fromSale(item, buyerId).toProtocol()
        );
        if (!this.saveValue(history))
            return false;

        this.addToCache(history.getAuctionId(), history);
        try {
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                    .post(new DownstreamAuctionHistoryUpsertEvent(history.toProtocol()));
        } catch (Exception ex) {
            DEBUG_LOGGER.error(DebugSourceImpl.AUCTION_HOUSE,
                    "Unable to broadcast history addition " + history.getAuctionId() + " (resync on startup)", ex);
        }
        return true;
    }

    public @NotNull List<com.planetrealms.protocol.auction.ProtocolAuctionHistoryItem> snapshot() {
        return this.getValues().stream().map(AuctionHistoryDocument::toProtocol).toList();
    }

    public void expireHistory() {
        final long cutoff = System.currentTimeMillis() - PRConfig.AuctionHouse.KEEP_HISTORY_TIME.get();
        for (AuctionHistoryDocument item : this.getValues()) {
            if (item.getSoldTimestamp() > cutoff)
                continue;

            try {
                final var result = this.getDatastore().find(this.getEntityClass())
                        .filter(Filters.eq("_id", item.getAuctionId()), Filters.lte("soldTimestamp", cutoff))
                        .delete();

                if (result.getDeletedCount() != 1)
                    continue;

                this.removeFromCache(item.getAuctionId());
                try {
                    INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                            .post(new DownstreamAuctionHistoryRemoveEvent(item.getAuctionId()));
                } catch (Exception ex) {
                    DEBUG_LOGGER.error(DebugSourceImpl.AUCTION_HOUSE,
                            "Unable to broadcast history removal " + item.getAuctionId(), ex);
                }
            } catch (Exception ex) {
                DEBUG_LOGGER.error(DebugSourceImpl.AUCTION_HOUSE,
                        "Unable to expire auction history " + item.getAuctionId(), ex);
            }
        }
    }

    @Override
    protected @NotNull UUID extractKeyFromValue(@NotNull AuctionHistoryDocument value) {
        return value.getAuctionId();
    }
}
