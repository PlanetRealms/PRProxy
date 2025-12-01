package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener.player;

import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.core.ProxyEventBus;
import gg.mylittleplanet.proxy.core.ProxyEventBusType;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyPlayerRedirectResponseEvent;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.player.ProxyPlayerRedirectEvent;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerManager;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerType;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(ProxyPlayerRedirectEvent.class)
public class ProxyPlayerRedirectListener implements EventSubscriber<ProxyPlayerRedirectEvent> {
    private final ProxyServer proxy = INSTANCE.getProxy();
    private final ProxyServerManager proxyServerManager = INSTANCE.getProxyServerManager();

    @Override
    public void onEvent(@NotNull ProxyPlayerRedirectEvent event) {
        final UUID playerId = event.getPlayerId();
        final ProxyServerType serverType = event.getServerType();
        final String instance = event.getInstanceId();
        final ProxyEventBus eventBus = INSTANCE.getBus(ProxyEventBusType.SKYBLOCK);

        this.proxy.getPlayer(playerId).ifPresent(player -> {
                    this.proxyServerManager.findBestServer(player, serverType).ifPresentOrElse(server -> {
                                if (event.isSendToServer())
                                    player.createConnectionRequest(server).fireAndForget();

                                eventBus.postToServer(new ProxyPlayerRedirectResponseEvent(playerId, server.getServerInfo().getName()), instance);
                            },
                            () -> eventBus.postToServer(new ProxyPlayerRedirectResponseEvent(playerId, null), instance));
                }
        );
    }
}
