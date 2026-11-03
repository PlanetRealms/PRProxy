package com.planetrealms.proxy.booster.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.booster.UpstreamGlobalBoosterAddEvent;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamGlobalBoosterAddEvent.class)
public class UpstreamGlobalBoosterAddListener implements ProtocolRPCEventSubscriber<UpstreamGlobalBoosterAddEvent> {
    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamGlobalBoosterAddEvent event) {
        return CompletableFuture.supplyAsync(() ->
                RPCResponse.forEvent(event, INSTANCE.getGlobalBoosterManager().addBooster(event.getBooster())));
    }
}
