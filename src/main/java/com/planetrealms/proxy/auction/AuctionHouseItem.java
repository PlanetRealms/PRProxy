package com.planetrealms.proxy.auction;

import com.planetrealms.protocol.auction.ProtocolAuctionItem;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.UUID;

/** Proxy-side auction view; MongoDB mapping lives in AuctionHouseDocument. */
@Getter
@RequiredArgsConstructor
@NotNullByDefault
public class AuctionHouseItem {
    private final ProtocolAuctionItem data;

    public static AuctionHouseItem fromProtocol(ProtocolAuctionItem data) {
        return new AuctionHouseItem(data);
    }

    public ProtocolAuctionItem toProtocol() {
        return this.data;
    }

    public UUID getAuctionId() {
        return this.data.auctionId();
    }

    public UUID getSellerId() {
        return this.data.sellerId();
    }

    public long getPrice() {
        return this.data.price();
    }

    public String getItemStack() {
        return this.data.itemNbt();
    }

    public long getExpireTimestamp() {
        return this.data.expireTimestamp();
    }

    public boolean isExpired() {
        return this.data.expired();
    }
}
