package com.planetrealms.proxy.auction.listener;

import com.planetrealms.protocol.annotation.PRRequestListener;
import com.planetrealms.protocol.communication.RequestHandler;

import com.planetrealms.protocol.communication.auction.AuctionExpiredItemsClaimRequest;
import com.planetrealms.protocol.auction.AuctionClaimResult;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
@PRRequestListener(AuctionExpiredItemsClaimRequest.class)
public class AuctionExpiredItemsClaimHandler implements RequestHandler<AuctionExpiredItemsClaimRequest, AuctionClaimResult> {

    @Override
    public CompletableFuture<AuctionClaimResult> handle(AuctionExpiredItemsClaimRequest event) {
        return CompletableFuture.supplyAsync(() ->
                INSTANCE.getAuctionHouseManager().claimExpiredItems(event.getSellerId(), event.getAuctionIds())
        );
    }
}
