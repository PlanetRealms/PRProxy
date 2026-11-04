package com.planetrealms.proxy.trade.listener;

import com.planetrealms.protocol.communication.trade.PlayerTradeCancelRequest;
import com.planetrealms.proxy.trade.ProxyTradeInfo;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNullByDefault;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

import java.util.concurrent.CompletableFuture;

@NotNullByDefault
public class PlayerTradeCancelHandler  {
    private final ProxyTradeManager tradeManager = INSTANCE.getProxyTradeManager();

    public CompletableFuture<Boolean> handle(PlayerTradeCancelRequest event) {
        final ProxyTradeInfo trade = tradeManager.get(event.getTradeId());
        final boolean cancelled = trade != null && trade.cancel(event.getPlayerId());
        if (cancelled)
            tradeManager.remove(event.getTradeId());
        return CompletableFuture.completedFuture(cancelled);
    }
}
