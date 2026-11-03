package com.planetrealms.proxy.auction.history;

import com.planetrealms.protocol.auction.ProtocolAuctionHistoryItem;
import com.planetrealms.proxy.auction.AuctionHouseItem;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.UUID;

/** Proxy-side auction history view; MongoDB mapping lives in AuctionHistoryDocument. */
@Getter
@RequiredArgsConstructor
@NotNullByDefault
public class AuctionHistoryItem {
    private final ProtocolAuctionHistoryItem data;

    public static AuctionHistoryItem fromProtocol(ProtocolAuctionHistoryItem data) {
        return new AuctionHistoryItem(data);
    }

    public static AuctionHistoryItem fromSale(AuctionHouseItem item, UUID buyerId) {
        final var listing = item.toProtocol();
        return new AuctionHistoryItem(new ProtocolAuctionHistoryItem(
                listing.auctionId(), listing.sellerId(), buyerId, listing.price(),
                listing.itemNbt(), System.currentTimeMillis()
        ));
    }

    public ProtocolAuctionHistoryItem toProtocol() {
        return this.data;
    }

    public UUID getAuctionId() {
        return this.data.auctionId();
    }

    public long getSoldTimestamp() {
        return this.data.soldTimestamp();
    }
}
