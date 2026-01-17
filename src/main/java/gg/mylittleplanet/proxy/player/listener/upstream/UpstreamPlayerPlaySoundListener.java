package gg.mylittleplanet.proxy.player.listener.upstream;

import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.player.UpstreamPlayerPlaySoundEvent;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@MLPProxyListener(UpstreamPlayerPlaySoundEvent.class)
public class UpstreamPlayerPlaySoundListener implements ProtocolEventSubscriber<UpstreamPlayerPlaySoundEvent> {
    private final ProxyServer proxyServer = MLPProxy.INSTANCE.getProxy();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerPlaySoundEvent event) {
        System.out.println("EVENT UPSTREAM PLAY SOUND RECEIVED");
        final UUID playerId = event.getPlayerId();
        System.out.println("PROXY PLAYER IS = " + proxyServer.getPlayer(playerId).isPresent());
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
