package gg.mylittleplanet.proxy.skyblock.server;

import gg.mylittleplanet.proxy.skyblock.balancing.BalancedServerFinder;
import gg.mylittleplanet.proxy.skyblock.balancing.impl.LobbyBalancedServerFinder;
import gg.mylittleplanet.proxy.skyblock.balancing.impl.PlanetBalancedServerFinder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@RequiredArgsConstructor
@Getter
public enum ProxyServerType {
    LOBBY(false, new LobbyBalancedServerFinder("LOBBY")),
    PLANETS(true, new PlanetBalancedServerFinder()),
    NETHER(false, new LobbyBalancedServerFinder("NETHER"));

    private final boolean hostMode;
    private final @NotNull BalancedServerFinder sorter;
}
