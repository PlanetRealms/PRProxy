package com.planetrealms.proxy.server.upstream.listener;

import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.server.UpstreamServerShutdownEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.proxy.planet.ProxyPlanetManager;
import com.planetrealms.proxy.server.downstream.GameServerIndexes;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.planetrealms.proxy.server.downstream.GameServerStatus;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamServerShutdownEvent.class)
public class UpstreamServerShutdownListener implements ProtocolEventSubscriber<UpstreamServerShutdownEvent> {
    private final ProxyPlanetManager proxyPlanetManager = INSTANCE.getProxyPlanetManager();
    private final ProxyTradeManager proxyTradeManager = INSTANCE.getProxyTradeManager();
    private final GameServerManager gameServerManager = INSTANCE.getGameServerManager();

    @Override
    public void onEventInternal(@NotNull UpstreamServerShutdownEvent event) {
        final String serverId = event.getOriginServerId();
        this.gameServerManager.updateByKey(serverId, GameServerIndexes.SERVER_STATUS_INDEX, GameServerStatus.SHUTDOWN);
        this.proxyPlanetManager.remove(serverId);

        this.proxyTradeManager.getValues().stream()
                .filter(tradeInfo -> tradeInfo.getPlayerInfoSet()
                        .stream()
                        .anyMatch(playerInfo -> playerInfo.playerServer().equals(serverId))
                )
                .forEach(tradeInfo -> this.proxyTradeManager.remove(tradeInfo.getTradeId()));
    }
}
