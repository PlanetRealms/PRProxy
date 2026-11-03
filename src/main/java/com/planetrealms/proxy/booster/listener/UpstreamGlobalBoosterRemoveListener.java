package com.planetrealms.proxy.booster.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.booster.UpstreamGlobalBoosterRemoveEvent;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamGlobalBoosterRemoveEvent.class)
public class UpstreamGlobalBoosterRemoveListener implements ProtocolRPCEventSubscriber<UpstreamGlobalBoosterRemoveEvent> {
    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamGlobalBoosterRemoveEvent event) {
        return CompletableFuture.supplyAsync(() ->
                RPCResponse.forEvent(event, INSTANCE.getGlobalBoosterManager().removeBooster(event.getBoosterId())));
    }
}
