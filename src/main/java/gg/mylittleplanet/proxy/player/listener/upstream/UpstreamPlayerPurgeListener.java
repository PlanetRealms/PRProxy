package gg.mylittleplanet.proxy.player.listener.upstream;

import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.commons.utils.ColorUtils;
import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.player.UpstreamPlayerPurgeEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamPlayerPurgeEvent.class)
public class UpstreamPlayerPurgeListener implements ProtocolEventSubscriber<UpstreamPlayerPurgeEvent> {
    private final ProxyServer server = INSTANCE.getProxy();
    private final MLPProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerPurgeEvent event) {
        final UUID playerId = event.getPlayerId();

        this.playerManager.remove(playerId);

        this.server.getPlayer(playerId).ifPresent(player ->
                player.disconnect(ColorUtils.color(
                        "<red>Your data has been purged"
                )));
    }
}
