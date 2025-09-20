package gg.mylittleplanet.proxy.two_factor_auth.listener;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.two_factor_auth.TwoFactorAuthManager;
import gg.mylittleplanet.proxy.two_factor_auth.event.impl.Proxy2FAVerifySuccessEvent;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@RequiredArgsConstructor
public class Proxy2FAVerifySuccessListener implements EventSubscriber<Proxy2FAVerifySuccessEvent> {
    private final TwoFactorAuthManager manager;
    
    @Override
    public void onEvent(@NotNull Proxy2FAVerifySuccessEvent event) {
        manager.remove(event.getPlayerId());
    }
}
