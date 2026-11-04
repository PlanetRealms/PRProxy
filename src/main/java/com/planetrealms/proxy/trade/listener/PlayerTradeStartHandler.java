package com.planetrealms.proxy.trade.listener;

import com.planetrealms.protocol.communication.trade.PlayerTradeStartRequest;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
public class PlayerTradeStartHandler  {
    private final ProxyTradeManager proxyTradeManager = INSTANCE.getProxyTradeManager();

    public CompletableFuture<UUID> handle(PlayerTradeStartRequest event) {
        final UUID tradeId = this.proxyTradeManager.createTrade(event.getPlayerTradeInfo());
        return CompletableFuture.completedFuture(tradeId);
    }
}
