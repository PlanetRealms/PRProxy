package com.planetrealms.proxy.trade.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.trade.UpstreamPlayerTradeStartEvent;
import com.planetrealms.protocol.trade.ProtocolPlayerTradeInfo;
import com.planetrealms.proxy.trade.ProxyTradeInfo;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlayerTradeStartEvent.class)
public class UpstreamPlayerTradeStartListener implements ProtocolRPCEventSubscriber<UpstreamPlayerTradeStartEvent> {
    private final ProxyTradeManager proxyTradeManager = INSTANCE.getProxyTradeManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamPlayerTradeStartEvent event) {
        final UUID tradeId = this.proxyTradeManager.getUnusedRandomId();
        final ProxyTradeInfo info = new ProxyTradeInfo(
                tradeId,
                event.getPlayerTradeInfo(),
                event.getPlayerTradeInfo()
                        .stream()
                        .map(ProtocolPlayerTradeInfo::playerId)
                        .collect(Collectors.toMap(
                                entry -> entry,
                                entry -> false
                        ))
        );
        this.proxyTradeManager.add(tradeId, info);

        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, tradeId));
    }
}
