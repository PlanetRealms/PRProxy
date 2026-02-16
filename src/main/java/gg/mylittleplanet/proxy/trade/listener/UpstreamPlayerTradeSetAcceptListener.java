package gg.mylittleplanet.proxy.trade.listener;

import gg.mylittleplanet.protocol.annotation.MLPRemoteListener;
import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.trade.UpstreamPlayerTradeSetAcceptEvent;
import gg.mylittleplanet.proxy.trade.ProxyTradeInfo;
import gg.mylittleplanet.proxy.trade.ProxyTradeManager;
import org.jspecify.annotations.NonNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPRemoteListener(UpstreamPlayerTradeSetAcceptEvent.class)
public class UpstreamPlayerTradeSetAcceptListener implements ProtocolEventSubscriber<UpstreamPlayerTradeSetAcceptEvent> {

    @Override
    public void onEventInternal(@NonNull UpstreamPlayerTradeSetAcceptEvent event) {
        final ProxyTradeInfo info = INSTANCE.getProxyTradeManager().get(event.getTradeId());
        if (info == null) return;

        info.cancelCountdown();
        info.getPlayerStatus().put(event.getPlayerId(), event.isAccepted());

        info.attemptStartCountdown();
    }
}
