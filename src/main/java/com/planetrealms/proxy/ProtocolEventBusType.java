package com.planetrealms.proxy;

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
    // FIXME NO 2FA FOR NOW. FIND EVERYWHERE AND REMOVE ONCE AUTH IS SETUP
    //TWO_FACTOR_AUTH("2fa.events"),

    /**
     * This proxy event bus is used for communication
     * regarding SkyBlock operations.
     */
    SKYBLOCK("proxy.events");

    private final @NotNull String queueNameSuffix;
}
