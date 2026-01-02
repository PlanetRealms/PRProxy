package gg.mylittleplanet.proxy.skyblock.server;

import com.google.common.base.Suppliers;
import gg.mylittleplanet.proxy.skyblock.balancing.ServerSorter;
import gg.mylittleplanet.proxy.skyblock.balancing.impl.LobbySorter;
import gg.mylittleplanet.proxy.skyblock.balancing.impl.PlanetSorter;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

@RequiredArgsConstructor
@Getter
public enum ProxyServerType {
    LOBBY(false, () -> new LobbySorter("LOBBY")),
    PLANETS(true, PlanetSorter::new),
    NETHER(false, () -> new LobbySorter("NETHER"));

    private final boolean hostMode;
    private final @NotNull Supplier<@NotNull ServerSorter> sorterSupplier;

    ProxyServerType(boolean hostMode,
                    @NotNull com.google.common.base.Supplier<@NotNull ServerSorter> supplier) {
        this.hostMode = hostMode;
        this.sorterSupplier = Suppliers.memoize(supplier);
    }
}
