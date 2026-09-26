package com.planetrealms.proxy.server.downstream;

import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.server.downstream.balancing.BalancedServerFinder;
import com.planetrealms.proxy.server.downstream.balancing.affinity.DefaultSocialAffinityProvider;
import com.planetrealms.proxy.server.downstream.balancing.impl.planet.PlanetBalancedServerFinder;
import com.planetrealms.proxy.server.downstream.balancing.impl.social.SocialBalancedServerFinder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@RequiredArgsConstructor
@Getter
public enum GameServerType {
    LOBBY(
            ProtocolServerType.LOBBY,
            new SocialBalancedServerFinder(new DefaultSocialAffinityProvider())
    ),
    PLANETS(
            ProtocolServerType.PLANETS,
            new PlanetBalancedServerFinder()
    ),
    NETHER(
            ProtocolServerType.NETHER,
            new SocialBalancedServerFinder(new DefaultSocialAffinityProvider())
    );

    private final @NotNull ProtocolServerType protocolType;
    private final @NotNull BalancedServerFinder<? extends GameServer> sorter;

    public static @NotNull GameServerType fromProtocol(@NotNull ProtocolServerType type) {
        return switch (type) {
            case LOBBY -> LOBBY;
            case PLANETS -> PLANETS;
            case NETHER -> NETHER;
            default -> throw new IllegalArgumentException("Unimplemented protocol server type: " + type + " for backend server type mapping.");
        };
    }
    
    public static boolean isProtocolType(@NotNull ProtocolServerType type) {
        return switch (type) {
            case LOBBY, PLANETS, NETHER -> true;
            default -> false;
        };
    }

    public boolean isSocial() {
        return this == LOBBY || this == NETHER;
    }
}