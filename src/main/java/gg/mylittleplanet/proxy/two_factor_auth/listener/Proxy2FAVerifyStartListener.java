package gg.mylittleplanet.proxy.two_factor_auth.listener;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.two_factor_auth.TwoFactorAuthManager;
import gg.mylittleplanet.proxy.two_factor_auth.event.impl.Proxy2FAVerifyStartEvent;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@RequiredArgsConstructor
public class Proxy2FAVerifyStartListener implements EventSubscriber<Proxy2FAVerifyStartEvent> {
    private final TwoFactorAuthManager manager;

    @Override
    public void onEvent(@NotNull Proxy2FAVerifyStartEvent event) {
        manager.add(event.getPlayerId());
    }
}
