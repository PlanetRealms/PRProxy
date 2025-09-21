package gg.mylittleplanet.proxy.two_factor_auth.event.impl;

import gg.mylittleplanet.proxy.two_factor_auth.event.ProxyEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Event sent to the proxy when a player starts the 2FA setup process.
 * This can be used to block certain actions on the proxy while the player is setting up 2FA.
 */
@RequiredArgsConstructor
@Getter
public class Proxy2FAVerifyStartEvent extends ProxyEvent {
    private final @NotNull UUID playerId;

    @Override
    public @NotNull String getEventId() {
        return "2fa_verify_start";
    }
}
