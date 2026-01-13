package gg.mylittleplanet.proxy.core;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@Getter
@RequiredArgsConstructor
public enum ProtocolEventBusType {
    /**
     * This proxy event bus is used for communication
     * regarding 2FA operations.
     */
    TWO_FACTOR_AUTH("2fa_events"),

    /**
     * This proxy event bus is used for communication
     * regarding SkyBlock operations.
     */
    SKYBLOCK("proxy_events");

    private final @NotNull String queueNameSuffix;
}
