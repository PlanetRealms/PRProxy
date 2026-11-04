package com.planetrealms.proxy.auction.listener;

import com.planetrealms.protocol.annotation.PRRequestListener;
import com.planetrealms.protocol.communication.RequestHandler;

import com.planetrealms.protocol.communication.auction.AuctionListingRemoveRequest;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
@PRRequestListener(AuctionListingRemoveRequest.class)
public class AuctionListingRemoveHandler implements RequestHandler<AuctionListingRemoveRequest, Boolean> {
    @Override
    public CompletableFuture<Boolean> handle(AuctionListingRemoveRequest event) {
        return CompletableFuture.supplyAsync(() ->
                INSTANCE.getAuctionHouseManager().removeListing(
                                event.getAuctionId(),
                                event.getSellerId()
                        )
        );
    }
}
