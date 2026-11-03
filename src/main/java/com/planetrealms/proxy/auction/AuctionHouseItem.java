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

/** MongoDB auction entity; the existing itemStack BSON field is already a serialized NBT string. */
@Entity(value = "auctions")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PUBLIC)
public class AuctionHouseItem {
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

    public static @NotNull AuctionHouseItem fromProtocol(@NotNull ProtocolAuctionItem item) {
        return new AuctionHouseItem(item.auctionId(), item.sellerId(), item.price(),
                item.itemNbt(), item.expireTimestamp(), item.expired());
    }
}
