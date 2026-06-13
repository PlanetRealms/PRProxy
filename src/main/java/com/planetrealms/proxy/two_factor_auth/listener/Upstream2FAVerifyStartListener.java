package com.planetrealms.proxy.two_factor_auth.listener;

import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.two_factor_auth.Upstream2FAVerifyStartEvent;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.proxy.two_factor_auth.TwoFactorAuthManager;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@PRRemoteListener(Upstream2FAVerifyStartEvent.class)
@RequiredArgsConstructor
public class Upstream2FAVerifyStartListener implements ProtocolEventSubscriber<Upstream2FAVerifyStartEvent> {
    private final TwoFactorAuthManager manager = PRProxy.INSTANCE.getTwoFactorAuthManager();

    @Override
    public void onEventInternal(@NotNull Upstream2FAVerifyStartEvent event) {
        manager.add(event.getPlayerId());
    }
}
