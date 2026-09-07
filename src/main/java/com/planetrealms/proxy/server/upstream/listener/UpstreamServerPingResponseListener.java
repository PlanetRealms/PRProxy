package com.planetrealms.proxy.server.upstream.listener;

import com.planetrealms.protocol.event.ProtocolEventSubscriber;
import com.planetrealms.protocol.event.server.UpstreamServerPingResponseEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.proxy.server.downstream.GameServerPingManager;
import org.jetbrains.annotations.NotNull;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamServerPingResponseEvent.class)
public class UpstreamServerPingResponseListener implements ProtocolEventSubscriber<UpstreamServerPingResponseEvent> {
    private final GameServerPingManager gameServerPingManager = INSTANCE.getGameServerPingManager();

    @Override
    public void onEventInternal(@NotNull UpstreamServerPingResponseEvent event) {
        this.gameServerPingManager.onResponse(event.getOriginServerId());
    }
}
