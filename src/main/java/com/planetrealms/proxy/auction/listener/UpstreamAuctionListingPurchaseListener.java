package com.planetrealms.proxy.auction.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.auction.UpstreamAuctionListingPurchaseEvent;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamAuctionListingPurchaseEvent.class)
public class UpstreamAuctionListingPurchaseListener implements ProtocolRPCEventSubscriber<UpstreamAuctionListingPurchaseEvent> {
    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamAuctionListingPurchaseEvent event) {
        return CompletableFuture.supplyAsync(() ->
                RPCResponse.forEvent(event, INSTANCE.getAuctionHouseManager().purchase(event.getAuctionId(), event.getBuyerId(), INSTANCE.getAuctionHistoryManager()))
        );
    }
}
