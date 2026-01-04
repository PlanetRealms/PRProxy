package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener.server;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.skyblock.planet.ProxyPlanetManager;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.server.ProxyServerShutdownEvent;
import gg.mylittleplanet.proxy.skyblock.redirect.RedirectedPlayerManager;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerManager;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerType;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(ProxyServerShutdownEvent.class)
public class ProxyServerShutdownListener implements EventSubscriber<ProxyServerShutdownEvent> {
    private final ProxyServerManager proxyServerManager = INSTANCE.getProxyServerManager();
    private final ProxyPlanetManager proxyPlanetManager = INSTANCE.getProxyPlanetManager();
    private final RedirectedPlayerManager redirectedPlayerManager = INSTANCE.getRedirectedPlayerManager();

    @Override
    public void onEvent(@NotNull ProxyServerShutdownEvent event) {
        final String serverId = event.getOriginServerId();
        final ProxyServerType sourceServerType = this.proxyServerManager.getAndRemove(serverId).serverType();
        final ProxyServerType newServerType = this.getNextServerType(sourceServerType);

        this.proxyPlanetManager.remove(serverId);

        for (UUID playerId : event.getPlayers())
            this.redirectedPlayerManager.add(playerId, newServerType);
    }

    private ProxyServerType getNextServerType(ProxyServerType serverType) {
        return this.proxyServerManager.getFilteredServers(serverType).isEmpty() ?
                ProxyServerType.LOBBY :
                serverType;
    }
}
