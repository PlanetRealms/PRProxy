package com.planetrealms.proxy.trade.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.trade.UpstreamPlayerTradeCancelEvent;
import com.planetrealms.proxy.trade.ProxyTradeInfo;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNullByDefault;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

import java.util.concurrent.CompletableFuture;

@PRRemoteListener(UpstreamPlayerTradeCancelEvent.class)
@NotNullByDefault
public class UpstreamPlayerTradeCancelListener implements ProtocolRPCEventSubscriber<UpstreamPlayerTradeCancelEvent> {
    private final ProxyTradeManager tradeManager = INSTANCE.getProxyTradeManager();

    @Override
    public CompletableFuture<RPCResponse<?>> onEventInternal(UpstreamPlayerTradeCancelEvent event) {
        final ProxyTradeInfo trade = tradeManager.get(event.getTradeId());
        final boolean cancelled = trade != null && trade.cancel(event.getPlayerId());
        if (cancelled)
            tradeManager.remove(event.getTradeId());
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, cancelled));
    }
}
