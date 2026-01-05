package gg.mylittleplanet.proxy.skyblock.server;

import gg.mylittleplanet.proxy.skyblock.balancing.BalanceServerFinder;
import gg.mylittleplanet.proxy.skyblock.balancing.impl.LobbyBalanceServerFinder;
import gg.mylittleplanet.proxy.skyblock.balancing.impl.PlanetBalanceServerFinder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@RequiredArgsConstructor
@Getter
public enum ProxyServerType {
    LOBBY(false, new LobbyBalanceServerFinder("LOBBY")),
    PLANETS(true, new PlanetBalanceServerFinder()),
    NETHER(false, new LobbyBalanceServerFinder("NETHER"));

    private final boolean hostMode;
    private final @NotNull BalanceServerFinder sorter;
}
