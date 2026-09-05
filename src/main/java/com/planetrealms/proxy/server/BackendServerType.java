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
    LIMBO(
            ProtocolServerType.LIMBO,
            (_, _) -> {
                System.out.println("SERVERS = " + PRProxy.INSTANCE.getServer().getAllServers().stream()
                        .map(s -> s.getServerInfo().getName())
                        .toList()
                );
                System.out.println("LIMBO ID = " + PRConfig.QUEUE_SERVER.get());
                return PRProxy.INSTANCE.getServer().getServer(PRConfig.QUEUE_SERVER.get()).orElse(null);
            }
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
            case LIMBO -> LIMBO;
            case PROXY -> throw new IllegalArgumentException("PROXY is not a backend server type");
        };
    }

    public boolean isSocial() {
        return this == LOBBY || this == NETHER;
    }
}