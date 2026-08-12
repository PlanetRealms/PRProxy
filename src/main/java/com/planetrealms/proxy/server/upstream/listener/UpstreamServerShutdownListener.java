package com.planetrealms.proxy.server.upstream.listener;

import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.server.UpstreamServerShutdownEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.proxy.connection.queue.QueueReleaseTask;
import com.planetrealms.proxy.planet.ProxyPlanetManager;
import com.planetrealms.proxy.server.BackendServerManager;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamServerShutdownEvent.class)
public class UpstreamServerShutdownListener implements ProtocolEventSubscriber<UpstreamServerShutdownEvent> {
    private final ProxyPlanetManager proxyPlanetManager = INSTANCE.getProxyPlanetManager();
    private final ProxyTradeManager proxyTradeManager = INSTANCE.getProxyTradeManager();
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();
    private final QueueReleaseTask queueReleaseTask = INSTANCE.getQueueReleaseTask();
    
    @Override
    public void onEventInternal(@NotNull UpstreamServerShutdownEvent event) {
        final String serverId = event.getOriginServerId();
        this.backendServerManager.remove(serverId);
        this.queueReleaseTask.requestRelease(
                "backend shutdown: " + serverId
        );
        DEBUG_LOGGER.info(
                DebugSourceImpl.BACKEND_PING,
                "Backend server " + serverId + " shut down; queued players remain in Limbo"
        );
        this.proxyPlanetManager.remove(serverId);

        this.proxyTradeManager.getValues().stream()
                .filter(tradeInfo -> tradeInfo.getPlayerInfoSet()
                        .stream()
                        .anyMatch(playerInfo -> playerInfo.playerServer().equals(serverId))
                )
                .forEach(tradeInfo -> this.proxyTradeManager.remove(tradeInfo.getTradeId()));
    }
}
