package com.planetrealms.proxy.auction.listener;

import com.planetrealms.protocol.communication.auction.AuctionExpiredItemsClaimRequest;
import com.planetrealms.protocol.auction.AuctionClaimResult;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
public class AuctionExpiredItemsClaimHandler  {

    public CompletableFuture<AuctionClaimResult> handle(AuctionExpiredItemsClaimRequest event) {
        return CompletableFuture.supplyAsync(() ->
                INSTANCE.getAuctionHouseManager().claimExpiredItems(event.getSellerId(), event.getAuctionIds())
        );
    }
}
