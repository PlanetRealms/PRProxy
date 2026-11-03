package com.planetrealms.proxy.auction;

import com.planetrealms.morphia.annotations.Entity;
import com.planetrealms.morphia.annotations.Id;
import com.planetrealms.protocol.auction.ProtocolAuctionItem;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Morphia adapter retaining the existing flat auctions BSON schema.
 * Keep the original discriminator for documents previously mapped as AuctionHouseItem.
 */
@Entity(value = "auctions", discriminator = "AuctionHouseItem")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PUBLIC)
public class AuctionHouseDocument {
    @Id
    private @NotNull UUID auctionId;
    private @NotNull UUID sellerId;
    private long price;
    private @NotNull String itemStack;
    private long expireTimestamp;
    private boolean expired;

    public @NotNull ProtocolAuctionItem toProtocol() {
        return new ProtocolAuctionItem(auctionId, sellerId, price, itemStack, expireTimestamp, expired);
    }

    public @NotNull AuctionHouseItem toItem() {
        return AuctionHouseItem.fromProtocol(this.toProtocol());
    }

    public static @NotNull AuctionHouseDocument fromProtocol(@NotNull ProtocolAuctionItem item) {
        return new AuctionHouseDocument(item.auctionId(), item.sellerId(), item.price(),
                item.itemNbt(), item.expireTimestamp(), item.expired());
    }
}
