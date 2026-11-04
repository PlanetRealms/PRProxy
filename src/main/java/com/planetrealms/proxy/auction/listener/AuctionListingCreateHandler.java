package com.planetrealms.proxy.auction.listener;

import com.planetrealms.protocol.annotation.PRRequestListener;
import com.planetrealms.protocol.communication.RequestHandler;

import com.planetrealms.protocol.communication.auction.AuctionListingCreateRequest;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
@PRRequestListener(AuctionListingCreateRequest.class)
public class AuctionListingCreateHandler implements RequestHandler<AuctionListingCreateRequest, Boolean> {
    @Override
    public CompletableFuture<Boolean> handle(AuctionListingCreateRequest event) {
        return CompletableFuture.supplyAsync(() ->
                INSTANCE.getAuctionHouseManager().createListing(event.getItem())
        );
    }
}
