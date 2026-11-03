package com.planetrealms.proxy.auction.history;

import com.planetrealms.morphia.annotations.Entity;
import com.planetrealms.morphia.annotations.Id;
import com.planetrealms.protocol.auction.ProtocolAuctionHistoryItem;
import com.planetrealms.proxy.auction.AuctionHouseItem;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/** Keeps the same collection and BSON field names as the former backend entity. */
@Entity(value = "auction.history")
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PUBLIC)
public class AuctionHistoryItem {
    @Id
    private @NotNull UUID auctionId;
    private @NotNull UUID sellerId;
    private @NotNull UUID buyerId;
    private long price;
    private @NotNull String itemStack;
    private long soldTimestamp;

    public static @NotNull AuctionHistoryItem fromSale(@NotNull AuctionHouseItem item, @NotNull UUID buyerId) {
        return new AuctionHistoryItem(item.getAuctionId(), item.getSellerId(), buyerId,
                item.getPrice(), item.getItemStack(), System.currentTimeMillis());
    }

    public @NotNull ProtocolAuctionHistoryItem toProtocol() {
        return new ProtocolAuctionHistoryItem(auctionId, sellerId, buyerId, price, itemStack, soldTimestamp);
    }
}
