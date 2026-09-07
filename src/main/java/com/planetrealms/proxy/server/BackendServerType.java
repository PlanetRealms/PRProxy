package com.planetrealms.proxy.server;

import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.balancing.BalancedServerFinder;
import com.planetrealms.proxy.balancing.affinity.DefaultSocialAffinityProvider;
import com.planetrealms.proxy.balancing.impl.planet.PlanetBalancedServerFinder;
import com.planetrealms.proxy.balancing.impl.social.SocialBalancedServerFinder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Set;

@RequiredArgsConstructor
@Getter
public enum BackendServerType {
    LOBBY(ProtocolServerType.LOBBY, new SocialBalancedServerFinder(new DefaultSocialAffinityProvider())),
    PLANETS(ProtocolServerType.PLANETS, new PlanetBalancedServerFinder()),
    NETHER(ProtocolServerType.NETHER, new SocialBalancedServerFinder(new DefaultSocialAffinityProvider())),
    QUEUE(
            ProtocolServerType.QUEUE,
            (_, _) -> PRProxy.INSTANCE.getServer().getServer(PRConfig.QUEUE_SERVER.get()).orElse(null)
    ),
    AUTH(
            ProtocolServerType.AUTH,
            (_, _) -> PRProxy.INSTANCE.getServer().getServer(PRConfig.AUTH_SERVER.get()).orElse(null)
    );

    private final @NotNull ProtocolServerType protocolType;
    private final @NotNull BalancedServerFinder sorter;

    @Unmodifiable
    public static final @NotNull Set<@NotNull BackendServerType> GAME_SERVERS = Set.of(LOBBY, NETHER, PLANETS);

    public static @NotNull BackendServerType getServerType(@NotNull ProtocolServerType type) {
        return switch (type) {
            case LOBBY -> LOBBY;
            case PLANETS -> PLANETS;
            case NETHER -> NETHER;
            case QUEUE -> QUEUE;
            case AUTH -> AUTH;
            case PROXY -> throw new IllegalArgumentException("PROXY is not a backend server type");
        };
    }

    public boolean isSocial() {
        return this == LOBBY || this == NETHER;
    }
}