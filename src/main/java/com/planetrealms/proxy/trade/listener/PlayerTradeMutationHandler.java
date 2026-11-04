package com.planetrealms.proxy.trade.listener;

import com.planetrealms.protocol.annotation.PRRequestListener;
import com.planetrealms.protocol.communication.RequestHandler;

import com.planetrealms.protocol.communication.trade.PlayerTradeMutationRequest;
import com.planetrealms.protocol.trade.ProtocolTradeSnapshot;
import com.planetrealms.proxy.trade.ProxyTradeInfo;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
@PRRequestListener(PlayerTradeMutationRequest.class)
public class PlayerTradeMutationHandler implements RequestHandler<PlayerTradeMutationRequest, ProtocolTradeSnapshot> {
    
    @Override
    public CompletableFuture<ProtocolTradeSnapshot> handle(PlayerTradeMutationRequest event) {
        final ProxyTradeInfo trade = INSTANCE.getProxyTradeManager().get(event.getTradeId());
        final ProtocolTradeSnapshot snapshot = trade == null
                ? new ProtocolTradeSnapshot(event.getTradeId(), -1, false, List.of())
                : trade.mutate(event);
        return CompletableFuture.completedFuture(snapshot);
    }
}
