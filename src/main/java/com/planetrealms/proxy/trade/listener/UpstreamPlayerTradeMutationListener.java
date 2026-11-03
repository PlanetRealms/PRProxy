package com.planetrealms.proxy.trade.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.trade.UpstreamPlayerTradeMutationEvent;
import com.planetrealms.protocol.trade.ProtocolTradeSnapshot;
import com.planetrealms.proxy.trade.ProxyTradeInfo;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlayerTradeMutationEvent.class)
@NotNullByDefault
public class UpstreamPlayerTradeMutationListener implements ProtocolRPCEventSubscriber<UpstreamPlayerTradeMutationEvent> {
    
    @Override
    public CompletableFuture<RPCResponse<?>> onEventInternal(UpstreamPlayerTradeMutationEvent event) {
        final ProxyTradeInfo trade = INSTANCE.getProxyTradeManager().get(event.getTradeId());
        final ProtocolTradeSnapshot snapshot = trade == null
                ? new ProtocolTradeSnapshot(event.getTradeId(), -1, false, List.of())
                : trade.mutate(event);
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, snapshot));
    }
}
