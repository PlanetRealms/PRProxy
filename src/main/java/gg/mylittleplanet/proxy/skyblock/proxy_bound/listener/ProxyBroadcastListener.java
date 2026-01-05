package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener;

import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.commons.utils.ColorUtils;
import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.ProxyBroadcastEvent;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(ProxyBroadcastEvent.class)
public class ProxyBroadcastListener implements EventSubscriber<ProxyBroadcastEvent> {
    private final ProxyServer server = INSTANCE.getProxy();
    @Override
    public void onEvent(@NotNull ProxyBroadcastEvent event) {
        final Component component = ColorUtils.color(
                event.getMessage()
        );

        this.server.getAllPlayers()
                .forEach(player -> player.sendMessage(component));
    }
}
