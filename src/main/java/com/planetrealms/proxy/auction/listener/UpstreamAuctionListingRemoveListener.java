package com.planetrealms.proxy.auction.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.auction.UpstreamAuctionListingRemoveEvent;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamAuctionListingRemoveEvent.class)
@NotNullByDefault
public class UpstreamAuctionListingRemoveListener implements ProtocolRPCEventSubscriber<UpstreamAuctionListingRemoveEvent> {
    @Override
    public CompletableFuture<RPCResponse<?>> onEventInternal(UpstreamAuctionListingRemoveEvent event) {
        return CompletableFuture.supplyAsync(() ->
                RPCResponse.forEvent(
                        event,
                        INSTANCE.getAuctionHouseManager().removeListing(
                                event.getAuctionId(),
                                event.getSellerId()
                        )
                )
        );
    }
}
