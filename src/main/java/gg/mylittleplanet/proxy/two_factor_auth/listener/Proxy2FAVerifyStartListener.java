package gg.mylittleplanet.proxy.two_factor_auth.listener;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.protocol.event.proxy.two_factor_auth.Proxy2FAVerifyStartEvent;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.two_factor_auth.TwoFactorAuthManager;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@MLPProxyListener(Proxy2FAVerifyStartEvent.class)
@RequiredArgsConstructor
public class Proxy2FAVerifyStartListener implements EventSubscriber<Proxy2FAVerifyStartEvent> {
    private final TwoFactorAuthManager manager = MLPProxy.INSTANCE.getTwoFactorAuthManager();

    @Override
    public void onEvent(@NotNull Proxy2FAVerifyStartEvent event) {
        manager.add(event.getPlayerId());
    }
}
