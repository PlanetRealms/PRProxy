package com.planetrealms.proxy.data;

import org.jetbrains.annotations.NotNullByDefault;

@NotNullByDefault
public interface ProtocolConvertible<P> {
    P toProtocol();
}
