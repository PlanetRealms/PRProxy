package com.planetrealms.proxy.trade.listener;

import com.planetrealms.protocol.annotation.PRRequestListener;
import com.planetrealms.protocol.communication.RequestHandler;

import com.planetrealms.protocol.communication.trade.PlayerTradeCancelRequest;
import com.planetrealms.proxy.trade.ProxyTradeInfo;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNullByDefault;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

import java.util.concurrent.CompletableFuture;

@NotNullByDefault
@PRRequestListener(PlayerTradeCancelRequest.class)
public class PlayerTradeCancelHandler implements RequestHandler<PlayerTradeCancelRequest, Boolean> {
    private final ProxyTradeManager tradeManager = INSTANCE.getProxyTradeManager();

    @Override
    public CompletableFuture<Boolean> handle(PlayerTradeCancelRequest event) {
        final ProxyTradeInfo trade = tradeManager.get(event.getTradeId());
        final boolean cancelled = trade != null && trade.cancel(event.getPlayerId());
        if (cancelled)
            tradeManager.remove(event.getTradeId());
        return CompletableFuture.completedFuture(cancelled);
    }
}
