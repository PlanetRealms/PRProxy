package com.planetrealms.proxy.trade;

import com.planetrealms.commons.data.DataMapManager;
import com.planetrealms.protocol.trade.ProtocolPlayerTradeInfo;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;

public class ProxyTradeManager extends DataMapManager<UUID, ProxyTradeInfo> {
    public synchronized @Nullable UUID createTrade(@NotNull Set<ProtocolPlayerTradeInfo> players) {
        if (players.size() != 2 || players.stream().map(ProtocolPlayerTradeInfo::playerId).distinct().count() != 2)
            return null;

        final Set<UUID> ids = players.stream().map(ProtocolPlayerTradeInfo::playerId)
                .collect(java.util.stream.Collectors.toSet());
        if (this.getValues().stream().anyMatch(trade -> tradeHasPlayer(trade, ids)))
            return null;

        UUID id = UUID.randomUUID();
        while (this.has(id))
            id = UUID.randomUUID();
        this.add(id, new ProxyTradeInfo(id, players));
        return id;
    }

    private static boolean tradeHasPlayer(ProxyTradeInfo trade, Set<UUID> ids) {
        return trade.getPlayerIds().stream().anyMatch(ids::contains);
    }
}
