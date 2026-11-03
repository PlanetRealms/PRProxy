package com.planetrealms.proxy.auction.history;

import com.planetrealms.morphia.annotations.Entity;
import com.planetrealms.morphia.annotations.Id;
import com.planetrealms.protocol.auction.ProtocolAuctionHistoryItem;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Morphia adapter retaining the existing flat auction.history BSON schema.
 * Keep the original discriminator for documents previously mapped as AuctionHistoryItem.
 */
@Entity(value = "auction.history", discriminator = "AuctionHistoryItem")
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PUBLIC)
public class AuctionHistoryDocument {
    @Id
    private @NotNull UUID auctionId;
    private @NotNull UUID sellerId;
    private @NotNull UUID buyerId;
    private long price;
    private @NotNull String itemStack;
    private long soldTimestamp;

    public @NotNull ProtocolAuctionHistoryItem toProtocol() {
        return new ProtocolAuctionHistoryItem(auctionId, sellerId, buyerId, price, itemStack, soldTimestamp);
    }

    public static @NotNull AuctionHistoryDocument fromProtocol(@NotNull ProtocolAuctionHistoryItem item) {
        return new AuctionHistoryDocument(item.auctionId(), item.sellerId(), item.buyerId(),
                item.price(), item.itemNbt(), item.soldTimestamp());
    }
}
