package com.planetrealms.proxy.trade.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.trade.UpstreamPlayerTradeStartEvent;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlayerTradeStartEvent.class)
@NotNullByDefault
public class UpstreamPlayerTradeStartListener implements ProtocolRPCEventSubscriber<UpstreamPlayerTradeStartEvent> {
    private final ProxyTradeManager proxyTradeManager = INSTANCE.getProxyTradeManager();

    @Override
    public CompletableFuture<RPCResponse<?>> onEventInternal(UpstreamPlayerTradeStartEvent event) {
        final UUID tradeId = this.proxyTradeManager.createTrade(event.getPlayerTradeInfo());
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, tradeId));
    }
}
