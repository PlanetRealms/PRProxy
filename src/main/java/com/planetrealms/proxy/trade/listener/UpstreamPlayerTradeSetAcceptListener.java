package com.planetrealms.proxy.trade.listener;

import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.trade.UpstreamPlayerTradeSetAcceptEvent;
import com.planetrealms.proxy.trade.ProxyTradeInfo;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamPlayerTradeSetAcceptEvent.class)
public class UpstreamPlayerTradeSetAcceptListener implements ProtocolEventSubscriber<UpstreamPlayerTradeSetAcceptEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerTradeSetAcceptEvent event) {
        final ProxyTradeInfo info = INSTANCE.getProxyTradeManager().get(event.getTradeId());
        if (info == null) return;

        info.cancelCountdown();
        info.getPlayerStatus().put(event.getPlayerId(), event.isAccepted());

        info.attemptStartCountdown();
    }
}
