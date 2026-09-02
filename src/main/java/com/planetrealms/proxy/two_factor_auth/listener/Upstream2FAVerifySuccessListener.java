package com.planetrealms.proxy.two_factor_auth.listener;

import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.two_factor_auth.Upstream2FAVerifySuccessEvent;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.two_factor_auth.TwoFactorAuthManager;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

// FIXME NO 2FA FOR NOW. FIND EVERYWHERE AND REMOVE ONCE AUTH IS SETUP
//@PRRemoteListener(Upstream2FAVerifySuccessEvent.class)
@RequiredArgsConstructor
public class Upstream2FAVerifySuccessListener implements ProtocolEventSubscriber<Upstream2FAVerifySuccessEvent> {
    private final TwoFactorAuthManager manager = PRProxy.INSTANCE.getTwoFactorAuthManager();
    
    @Override
    public void onEventInternal(@NotNull Upstream2FAVerifySuccessEvent event) {
        manager.remove(event.getPlayerId());
    }
}
