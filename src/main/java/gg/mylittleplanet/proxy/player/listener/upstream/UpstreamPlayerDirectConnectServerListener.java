package gg.mylittleplanet.proxy.player.listener.upstream;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.annotation.MLPRemoteListener;
import gg.mylittleplanet.protocol.event.player.connection.UpstreamPlayerDirectConnectServerEvent;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPRemoteListener(UpstreamPlayerDirectConnectServerEvent.class)
public class UpstreamPlayerDirectConnectServerListener implements ProtocolEventSubscriber<UpstreamPlayerDirectConnectServerEvent> {
    private final MLPProxyPlayerManager playerManager = INSTANCE.getProxyPlayerManager();

    @Override
    public void onEventInternal(@NotNull UpstreamPlayerDirectConnectServerEvent event) {
        final RegisteredServer server = INSTANCE.getProxy().getServer(event.getServerName()).orElse(null);
        if (server == null) return;

        INSTANCE.getProxy().getPlayer(event.getPlayerId()).ifPresent(player ->
                player.createConnectionRequest(server).fireAndForget()
        );
    }
}
