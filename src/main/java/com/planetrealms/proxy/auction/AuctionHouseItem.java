package com.planetrealms.proxy.auction;

import com.planetrealms.morphia.annotations.Entity;
import com.planetrealms.morphia.annotations.Id;
import com.planetrealms.protocol.auction.ProtocolAuctionItem;
import com.planetrealms.protocol.data.ProtocolConvertible;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.UUID;

/** MongoDB auction entity; the existing itemStack BSON field is already a serialized NBT string. */
@Entity(value = "auctions")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@NotNullByDefault
public class AuctionHouseItem implements ProtocolConvertible<ProtocolAuctionItem> {
    @Id
    private UUID auctionId;
    private UUID sellerId;
    private long price;
    private String itemStack;
    private long expireTimestamp;
    private boolean expired;

    @Override
    public ProtocolAuctionItem toProtocol() {
        return new ProtocolAuctionItem(auctionId, sellerId, price, itemStack, expireTimestamp, expired);
    }

    public static AuctionHouseItem fromProtocol(ProtocolAuctionItem item) {
        return new AuctionHouseItem(
                item.auctionId(),
                item.sellerId(), 
                item.price(),
                item.itemNbt(), 
                item.expireTimestamp(),
                item.expired()
        );
    }
}
