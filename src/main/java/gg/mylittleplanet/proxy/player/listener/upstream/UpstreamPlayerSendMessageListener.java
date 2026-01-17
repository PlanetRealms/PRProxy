package gg.mylittleplanet.proxy.player.listener.upstream;

import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.player.UpstreamPlayerSendMessageEvent;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import org.jetbrains.annotations.NotNull;

@MLPProxyListener(UpstreamPlayerSendMessageEvent.class)
public class UpstreamPlayerSendMessageListener implements ProtocolEventSubscriber<UpstreamPlayerSendMessageEvent> {
    private final ProxyServer proxyServer = MLPProxy.INSTANCE.getProxy();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerSendMessageEvent event) {
        event.getPlayersIds().forEach(playerId ->
                proxyServer.getPlayer(playerId)
                        .ifPresentOrElse(
                                player -> player.sendMessage(event.getMessage()),
                                () -> MLPProxy.DEBUG_LOGGER.error(
                                        DebugSourceImpl.PROTOCOL_COMMUNICATION,
                                        "Could not play message for proxy player " + playerId + " - player not found!"
                                )
                        )
        );
    }
}
