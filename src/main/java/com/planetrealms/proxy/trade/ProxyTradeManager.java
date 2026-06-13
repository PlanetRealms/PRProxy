package com.planetrealms.proxy.trade;

import com.planetrealms.commons.data.DataMapManager;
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
