package gg.mylittleplanet.proxy.trade;

import gg.mylittleplanet.commons.data.DataMapManager;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class ProxyTradeManager extends DataMapManager<UUID, ProxyTradeInfo> {

    public @NotNull UUID getUnusedRandomId() {
        UUID random = UUID.randomUUID();
        while (this.has(random))
            random = UUID.randomUUID();

        return random;
    }
}
