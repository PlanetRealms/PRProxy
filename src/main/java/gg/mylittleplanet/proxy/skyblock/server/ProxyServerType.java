package gg.mylittleplanet.proxy.skyblock.server;

import gg.mylittleplanet.proxy.skyblock.balancing.ServerSorter;
import gg.mylittleplanet.proxy.skyblock.balancing.impl.LobbySorter;
import gg.mylittleplanet.proxy.skyblock.balancing.impl.PlanetSorter;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

@RequiredArgsConstructor
@Getter
public enum ProxyServerType {
    LOBBY(false, new LobbySorter("LOBBY")),
    PLANETS(true, new PlanetSorter()),
    NETHER(false, new LobbySorter("NETHER"));

    private final boolean hostMode;
    private final @NotNull ServerSorter serverSorter;
}
