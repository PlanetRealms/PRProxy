package com.planetrealms.proxy.trade.listener;

import com.planetrealms.protocol.annotation.PRRequestListener;
import com.planetrealms.protocol.communication.RequestHandler;

import com.planetrealms.protocol.communication.trade.PlayerTradeStartRequest;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
@PRRequestListener(PlayerTradeStartRequest.class)
public class PlayerTradeStartHandler implements RequestHandler<PlayerTradeStartRequest, UUID> {
    private final ProxyTradeManager proxyTradeManager = INSTANCE.getProxyTradeManager();

    @Override
    public CompletableFuture<UUID> handle(PlayerTradeStartRequest event) {
        final UUID tradeId = this.proxyTradeManager.createTrade(event.getPlayerTradeInfo());
        return CompletableFuture.completedFuture(tradeId);
    }
}
