package gg.mylittleplanet.proxy.two_factor_auth.listener;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.two_factor_auth.Upstream2FAVerifyStartEvent;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.two_factor_auth.TwoFactorAuthManager;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@MLPProxyListener(Upstream2FAVerifyStartEvent.class)
@RequiredArgsConstructor
public class Upstream2FAVerifyStartListener implements ProtocolEventSubscriber<Upstream2FAVerifyStartEvent> {
    private final TwoFactorAuthManager manager = MLPProxy.INSTANCE.getTwoFactorAuthManager();

    @Override
    public void onEventInternal(@NotNull Upstream2FAVerifyStartEvent event) {
        manager.add(event.getPlayerId());
    }
}
