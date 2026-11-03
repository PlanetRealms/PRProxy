package com.planetrealms.proxy.auction.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.auction.UpstreamAuctionExpiredItemsClaimEvent;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamAuctionExpiredItemsClaimEvent.class)
public class UpstreamAuctionExpiredItemsClaimListener implements ProtocolRPCEventSubscriber<UpstreamAuctionExpiredItemsClaimEvent> {

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamAuctionExpiredItemsClaimEvent event) {
        return CompletableFuture.supplyAsync(() ->
                RPCResponse.forEvent(event,
                        INSTANCE.getAuctionHouseManager().claimExpiredItems(event.getSellerId(), event.getAuctionIds()))
        );
    }
}
