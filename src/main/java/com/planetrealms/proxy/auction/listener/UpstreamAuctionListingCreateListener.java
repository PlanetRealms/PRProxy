package com.planetrealms.proxy.auction.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.auction.UpstreamAuctionListingCreateEvent;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamAuctionListingCreateEvent.class)
public class UpstreamAuctionListingCreateListener implements ProtocolRPCEventSubscriber<UpstreamAuctionListingCreateEvent> {
    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamAuctionListingCreateEvent event) {
        return CompletableFuture.supplyAsync(() ->
                RPCResponse.forEvent(event, INSTANCE.getAuctionHouseManager().createListing(event.getItem()))
        );
    }
}
