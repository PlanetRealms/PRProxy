package gg.mylittleplanet.proxy.two_factor_auth.listener;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.protocol.event.two_factor_auth.Upstream2FAVerifySuccessEvent;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.two_factor_auth.TwoFactorAuthManager;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@MLPProxyListener(Upstream2FAVerifySuccessEvent.class)
@RequiredArgsConstructor
public class Upstream2FAVerifySuccessListener implements EventSubscriber<Upstream2FAVerifySuccessEvent> {
    private final TwoFactorAuthManager manager = MLPProxy.INSTANCE.getTwoFactorAuthManager();
    
    @Override
    public void onEvent(@NotNull Upstream2FAVerifySuccessEvent event) {
        manager.remove(event.getPlayerId());
    }
}
