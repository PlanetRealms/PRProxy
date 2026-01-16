package gg.mylittleplanet.proxy.player.listener.upstream;

import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.commons.utils.ColorUtils;
import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.player.UpstreamPlayerBroadcastEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamPlayerBroadcastEvent.class)
public class UpstreamPlayerBroadcastListener implements ProtocolEventSubscriber<UpstreamPlayerBroadcastEvent> {
    private final ProxyServer server = INSTANCE.getProxy();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerBroadcastEvent event) {
        final Component component = ColorUtils.color(
                event.getMessage()
        );

        this.server.getAllPlayers()
                .forEach(player -> player.sendMessage(component));
    }
}
