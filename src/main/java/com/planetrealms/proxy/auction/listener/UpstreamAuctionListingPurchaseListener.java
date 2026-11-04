package com.planetrealms.proxy.auction.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.auction.UpstreamAuctionListingPurchaseEvent;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamAuctionListingPurchaseEvent.class)
@NotNullByDefault
public class UpstreamAuctionListingPurchaseListener implements ProtocolRPCEventSubscriber<UpstreamAuctionListingPurchaseEvent> {
    @Override
    public CompletableFuture<RPCResponse<?>> onEventInternal(UpstreamAuctionListingPurchaseEvent event) {
        return CompletableFuture.supplyAsync(() ->
                RPCResponse.forEvent(
                        event,
                        INSTANCE.getAuctionHouseManager().purchase(
                                event.getAuctionId(),
                                event.getBuyerId(),
                                INSTANCE.getAuctionHistoryManager()
                        )
                )
        );
    }
}
