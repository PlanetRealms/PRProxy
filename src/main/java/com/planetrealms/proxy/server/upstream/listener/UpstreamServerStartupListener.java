package com.planetrealms.proxy.server.upstream.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.server.UpstreamServerStartupEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.proxy.balancing.impl.social.SocialServerState;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.planetrealms.proxy.server.downstream.ProtocolServerFactory;
import com.planetrealms.proxy.server.downstream.SocialGameServer;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamServerStartupEvent.class)
public class UpstreamServerStartupListener implements ProtocolRPCEventSubscriber<UpstreamServerStartupEvent> {
    private final GameServerManager gameServerManager = INSTANCE.getGameServerManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamServerStartupEvent event) {
        final var backendServer = ProtocolServerFactory.fromProtocol(event.getServerData());
        gameServerManager.add(backendServer);

        if (backendServer instanceof SocialGameServer socialServer) 
            socialServer.setActivityState(SocialServerState.RESERVE);

        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, true));
    }
}
