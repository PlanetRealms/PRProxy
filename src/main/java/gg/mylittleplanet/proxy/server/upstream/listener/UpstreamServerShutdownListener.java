package gg.mylittleplanet.proxy.server.upstream.listener;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.server.UpstreamServerShutdownEvent;
import gg.mylittleplanet.protocol.annotation.MLPRemoteListener;
import gg.mylittleplanet.proxy.planet.ProxyPlanetManager;
import gg.mylittleplanet.proxy.server.BackendServerManager;
import gg.mylittleplanet.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPRemoteListener(UpstreamServerShutdownEvent.class)
public class UpstreamServerShutdownListener implements ProtocolEventSubscriber<UpstreamServerShutdownEvent> {
    private final ProxyPlanetManager proxyPlanetManager = INSTANCE.getProxyPlanetManager();
    private final ProxyTradeManager proxyTradeManager = INSTANCE.getProxyTradeManager();
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();

    @Override
    public void onEventInternal(@NotNull UpstreamServerShutdownEvent event) {
        final String serverId = event.getOriginServerId();
        this.backendServerManager.remove(serverId);
        this.proxyPlanetManager.remove(serverId);

        this.proxyTradeManager.getValues().stream()
                .filter(tradeInfo -> tradeInfo.getPlayerInfoSet()
                        .stream()
                        .anyMatch(playerInfo -> playerInfo.playerServer().equals(serverId))
                )
                .forEach(tradeInfo -> this.proxyTradeManager.remove(tradeInfo.getTradeId()));
    }
}
