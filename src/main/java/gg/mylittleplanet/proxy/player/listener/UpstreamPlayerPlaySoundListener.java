package gg.mylittleplanet.proxy.player.listener;

import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.protocol.event.player.UpstreamPlayerPlaySoundEvent;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@MLPProxyListener(UpstreamPlayerPlaySoundEvent.class)
public class UpstreamPlayerPlaySoundListener implements EventSubscriber<UpstreamPlayerPlaySoundEvent> {
    private final ProxyServer proxyServer = MLPProxy.INSTANCE.getProxy();

    @Override
    public void onEvent(@NotNull UpstreamPlayerPlaySoundEvent event) {
        final UUID playerId = event.getPlayerId();
        proxyServer.getPlayer(playerId)
                .ifPresentOrElse(
                        player -> event.getSound().play(player),
                        () -> MLPProxy.DEBUG_LOGGER.error(
                                DebugSourceImpl.PROXY_SOUNDS,
                                "Could not play sound for proxy player " + playerId + " - player not found!"
                        )
                );
    }
}
