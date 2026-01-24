package gg.mylittleplanet.proxy.server.upstream.listener;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.server.UpstreamServerShutdownEvent;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.planet.ProxyPlanetManager;
import gg.mylittleplanet.proxy.redirect.RedirectedPlayerManager;
import gg.mylittleplanet.proxy.server.BackendServerManager;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamServerShutdownEvent.class)
public class UpstreamServerShutdownListener implements ProtocolEventSubscriber<UpstreamServerShutdownEvent> {
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();
    private final ProxyPlanetManager proxyPlanetManager = INSTANCE.getProxyPlanetManager();
    private final RedirectedPlayerManager redirectedPlayerManager = INSTANCE.getRedirectedPlayerManager();

    @Override
    public void onEventInternal(@NotNull UpstreamServerShutdownEvent event) {
        final String serverId = event.getOriginServerId();
        final ProtocolServerType sourceServerType = this.backendServerManager.getAndRemove(serverId).serverType();
        final ProtocolServerType newServerType = this.getNextServerType(sourceServerType);

        this.proxyPlanetManager.remove(serverId);

        for (UUID playerId : event.getPlayers())
            this.redirectedPlayerManager.add(playerId, newServerType);
    }

    private ProtocolServerType getNextServerType(ProtocolServerType serverType) {
        return this.backendServerManager.getFilteredServers(serverType).isEmpty()
                ? ProtocolServerType.LOBBY
                : serverType;
    }
}
