package com.planetrealms.proxy.auction.listener;

import com.planetrealms.protocol.communication.auction.AuctionListingPurchaseRequest;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
public class AuctionListingPurchaseHandler  {
    public CompletableFuture<Boolean> handle(AuctionListingPurchaseRequest event) {
        return CompletableFuture.supplyAsync(() ->
                INSTANCE.getAuctionHouseManager().purchase(
                                event.getAuctionId(),
                                event.getBuyerId(),
                                INSTANCE.getAuctionHistoryManager()
                        )
        );
    }
}
