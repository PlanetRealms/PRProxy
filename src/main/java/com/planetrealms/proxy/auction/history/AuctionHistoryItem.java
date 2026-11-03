package com.planetrealms.proxy.auction.history;

import com.planetrealms.morphia.annotations.Entity;
import com.planetrealms.morphia.annotations.Id;
import com.planetrealms.protocol.auction.ProtocolAuctionHistoryItem;
import com.planetrealms.protocol.data.ProtocolConvertible;
import com.planetrealms.proxy.auction.AuctionHouseItem;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.UUID;

/** Keeps the same collection and BSON field names as the former backend entity. */
@Entity(value = "auction.history")
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@NotNullByDefault
public class AuctionHistoryItem implements ProtocolConvertible<ProtocolAuctionHistoryItem> {
    @Id
    private UUID auctionId;
    private UUID sellerId;
    private UUID buyerId;
    private long price;
    private String itemStack;
    private long soldTimestamp;

    public static AuctionHistoryItem fromSale(AuctionHouseItem item, UUID buyerId) {
        return new AuctionHistoryItem(
                item.getAuctionId(),
                item.getSellerId(), 
                buyerId,
                item.getPrice(), 
                item.getItemStack(),
                System.currentTimeMillis()
        );
    }

    @Override
    public ProtocolAuctionHistoryItem toProtocol() {
        return new ProtocolAuctionHistoryItem(auctionId, sellerId, buyerId, price, itemStack, soldTimestamp);
    }
}
