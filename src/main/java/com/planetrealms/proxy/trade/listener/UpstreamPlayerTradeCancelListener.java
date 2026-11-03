package com.planetrealms.proxy.trade.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.trade.UpstreamPlayerTradeCancelEvent;
import com.planetrealms.proxy.trade.ProxyTradeInfo;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

import java.util.concurrent.CompletableFuture;

@PRRemoteListener(UpstreamPlayerTradeCancelEvent.class)
public class UpstreamPlayerTradeCancelListener implements ProtocolRPCEventSubscriber<UpstreamPlayerTradeCancelEvent> {

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamPlayerTradeCancelEvent event) {
        final ProxyTradeInfo trade = INSTANCE.getProxyTradeManager().get(event.getTradeId());
        final boolean cancelled = trade != null && trade.cancel(event.getPlayerId());
        if (cancelled)
            INSTANCE.getProxyTradeManager().remove(event.getTradeId());
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, cancelled));
    }
}
