package com.planetrealms.proxy.server.upstream.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.server.UpstreamServerStartupEvent;
import com.planetrealms.protocol.server.ServerStartupData;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.planetrealms.proxy.server.downstream.GameServerStatus;
import com.planetrealms.proxy.server.downstream.ProtocolServerFactory;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamServerStartupEvent.class)
@NotNullByDefault
public class UpstreamServerStartupListener implements ProtocolRPCEventSubscriber<UpstreamServerStartupEvent> {
    private final GameServerManager gameServerManager = INSTANCE.getGameServerManager();

    @Override
    public CompletableFuture<RPCResponse<?>> onEventInternal(UpstreamServerStartupEvent event) {
        final var backendServer = ProtocolServerFactory.fromProtocol(event.getServerData(), GameServerStatus.AVAILABLE);
        gameServerManager.add(backendServer);

        return CompletableFuture.completedFuture(
                RPCResponse.forEvent(
                        event,
                        new ServerStartupData(true,
                                INSTANCE.getAuctionHouseManager().snapshot(),
                                INSTANCE.getAuctionHistoryManager().snapshot(),
                                INSTANCE.getGlobalBoosterManager().snapshot()
                        )
                )
        );
    }
}
