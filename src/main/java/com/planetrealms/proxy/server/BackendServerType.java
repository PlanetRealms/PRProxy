package com.planetrealms.proxy.server;

import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.balancing.BalancedServerFinder;
import com.planetrealms.proxy.balancing.impl.LobbyBalancedServerFinder;
import com.planetrealms.proxy.balancing.impl.PlanetBalancedServerFinder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@RequiredArgsConstructor
@Getter
public enum BackendServerType {
    LOBBY(new LobbyBalancedServerFinder("LOBBY")),
    PLANETS(new PlanetBalancedServerFinder()),
    NETHER(new LobbyBalancedServerFinder("NETHER"));

    private final @NotNull BalancedServerFinder sorter;

    public static @NotNull BackendServerType getServerType(@NotNull ProtocolServerType serverType) {
        return switch (serverType) {
            case LOBBY -> LOBBY;
            case PLANETS -> PLANETS;
            case NETHER -> NETHER;
            case PROXY -> throw new IllegalArgumentException("PROXY is not a valid BackendServerType");
        };
    }
}
