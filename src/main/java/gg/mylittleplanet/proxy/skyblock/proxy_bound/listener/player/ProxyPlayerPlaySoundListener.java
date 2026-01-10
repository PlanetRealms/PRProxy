package gg.mylittleplanet.proxy.skyblock.proxy_bound.listener.player;

import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.logger.DebugSource;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.player.ProxyPlayerPlaySoundEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@MLPProxyListener(ProxyPlayerPlaySoundEvent.class)
public class ProxyPlayerPlaySoundListener implements EventSubscriber<ProxyPlayerPlaySoundEvent> {
    private final ProxyServer proxyServer = MLPProxy.INSTANCE.getProxy();

    @Override
    public void onEvent(@NotNull ProxyPlayerPlaySoundEvent event) {
        final UUID playerId = event.getPlayerId();
        proxyServer.getPlayer(playerId)
                .ifPresentOrElse(
                        player -> event.getSound().play(player),
                        () -> MLPProxy.DEBUG_LOGGER.error(
                                DebugSource.PROXY_SOUNDS,
                                "Could not play sound for proxy player " + playerId + " - player not found!"
                        )
                );
    }
}
