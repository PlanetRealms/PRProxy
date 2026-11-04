package com.planetrealms.proxy.auction.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.auction.UpstreamAuctionListingCreateEvent;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamAuctionListingCreateEvent.class)
@NotNullByDefault
public class UpstreamAuctionListingCreateListener implements ProtocolRPCEventSubscriber<UpstreamAuctionListingCreateEvent> {
    @Override
    public CompletableFuture<RPCResponse<?>> onEventInternal(UpstreamAuctionListingCreateEvent event) {
        return CompletableFuture.supplyAsync(() ->
                RPCResponse.forEvent(
                        event, 
                        INSTANCE.getAuctionHouseManager().createListing(event.getItem())
                )
        );
    }
}
