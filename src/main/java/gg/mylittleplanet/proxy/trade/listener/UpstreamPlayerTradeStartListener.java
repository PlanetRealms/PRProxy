package gg.mylittleplanet.proxy.trade.listener;

import gg.mylittleplanet.event.impl.rabbitmq.rpc.RPCResponse;
import gg.mylittleplanet.protocol.annotation.MLPRemoteListener;
import gg.mylittleplanet.protocol.event.ProtocolRPCEventSubscriber;
import gg.mylittleplanet.protocol.event.trade.UpstreamPlayerTradeStartEvent;
import gg.mylittleplanet.protocol.trade.ProtocolPlayerTradeInfo;
import gg.mylittleplanet.proxy.trade.ProxyTradeInfo;
import gg.mylittleplanet.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPRemoteListener(UpstreamPlayerTradeStartEvent.class)
public class UpstreamPlayerTradeStartListener implements ProtocolRPCEventSubscriber<UpstreamPlayerTradeStartEvent> {
    private final ProxyTradeManager proxyTradeManager = INSTANCE.getProxyTradeManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NonNull UpstreamPlayerTradeStartEvent event) {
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
