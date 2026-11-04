package com.planetrealms.proxy.server.listener;

import com.planetrealms.protocol.communication.server.ServerShutdownNotification;
import com.planetrealms.proxy.planet.ProxyPlanetManager;
import com.planetrealms.proxy.server.downstream.GameServerIndexes;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.planetrealms.proxy.server.downstream.GameServerStatus;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class ServerShutdownHandler  {
    private final ProxyPlanetManager proxyPlanetManager = INSTANCE.getProxyPlanetManager();
    private final ProxyTradeManager proxyTradeManager = INSTANCE.getProxyTradeManager();
    private final GameServerManager gameServerManager = INSTANCE.getGameServerManager();

    public void handle(@NotNull ServerShutdownNotification event) {
        final String serverId = event.getOriginInstanceId();
        this.gameServerManager.updateByKey(serverId, GameServerIndexes.SERVER_STATUS_INDEX, GameServerStatus.SHUTDOWN);
        this.proxyPlanetManager.remove(serverId);

        this.proxyTradeManager.getValues().stream()
                .filter(tradeInfo -> tradeInfo.cancelForServer(serverId))
                .map(tradeInfo -> tradeInfo.getTradeId())
                .forEach(this.proxyTradeManager::remove);
    }
}
