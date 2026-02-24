package gg.mylittleplanet.proxy.trade.listener;

import gg.mylittleplanet.event.impl.rabbitmq.rpc.RPCResponse;
import gg.mylittleplanet.protocol.annotation.MLPRemoteListener;
import gg.mylittleplanet.protocol.event.ProtocolRPCEventSubscriber;
import gg.mylittleplanet.protocol.event.trade.UpstreamPlayerTradeCancelEvent;
import gg.mylittleplanet.proxy.trade.ProxyTradeInfo;

import org.jspecify.annotations.NonNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

import java.util.concurrent.CompletableFuture;

@MLPRemoteListener(UpstreamPlayerTradeCancelEvent.class)
public class UpstreamPlayerTradeCancelListener implements ProtocolRPCEventSubscriber<UpstreamPlayerTradeCancelEvent> {

    @Override
    public CompletableFuture<RPCResponse<?>> onEventInternal(@NonNull UpstreamPlayerTradeCancelEvent event) {
        final ProxyTradeInfo trade = INSTANCE.getProxyTradeManager().get(event.getTradeId());
        if (trade == null)
            return CompletableFuture.completedFuture(RPCResponse.forEvent(event, false));

        INSTANCE.getProxyTradeManager().remove(event.getTradeId());
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, true));
    }
}
