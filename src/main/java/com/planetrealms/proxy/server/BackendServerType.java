package com.planetrealms.proxy.server;

import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.balancing.BalancedServerFinder;
import com.planetrealms.proxy.balancing.impl.PlanetBalancedServerFinder;
import com.planetrealms.proxy.balancing.impl.SocialBalancedServerFinder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@RequiredArgsConstructor
@Getter
public enum BackendServerType {
    LOBBY(ProtocolServerType.LOBBY, new SocialBalancedServerFinder(ProtocolServerType.LOBBY)),
    PLANETS(ProtocolServerType.PLANETS, new PlanetBalancedServerFinder()),
    NETHER(ProtocolServerType.NETHER, new SocialBalancedServerFinder(ProtocolServerType.NETHER)),
    LIMBO(ProtocolServerType.LIMBO, null);

    private final @NotNull ProtocolServerType protocolType;
    private final @Nullable BalancedServerFinder sorter;

    public static @NotNull BackendServerType getServerType(@NotNull ProtocolServerType type) {
        return switch (type) {
            case LOBBY -> LOBBY;
            case PLANETS -> PLANETS;
            case NETHER -> NETHER;
            case LIMBO -> LIMBO;
            case PROXY -> throw new IllegalArgumentException("PROXY is not a backend server type");
        };
    }
}