package gg.mylittleplanet.proxy;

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
    TWO_FACTOR_AUTH("2fa.events"),

    /**
     * This proxy event bus is used for communication
     * regarding SkyBlock operations.
     */
    SKYBLOCK("proxy.events"),
    /**
     * This proxy event bus is used for RPCs.
     * Do not use directly.
     */
    RPC("rpc");

    private final @NotNull String queueNameSuffix;
}
