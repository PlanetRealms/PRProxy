package com.planetrealms.proxy;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@Getter
@RequiredArgsConstructor
public enum ProtocolEventBusType {
    /**
     * This proxy event bus is used for communication
     * regarding SkyBlock operations.
     */
    SKYBLOCK("proxy.events");

    private final @NotNull String queueNameSuffix;
}
