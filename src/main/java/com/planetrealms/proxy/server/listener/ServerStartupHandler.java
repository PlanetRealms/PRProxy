package com.planetrealms.proxy.server.listener;

import com.planetrealms.protocol.annotation.PRRequestListener;
import com.planetrealms.protocol.communication.RequestHandler;

import com.planetrealms.protocol.communication.server.ServerStartupRequest;
import com.planetrealms.protocol.server.ServerStartupData;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.planetrealms.proxy.server.downstream.GameServerStatus;
import com.planetrealms.proxy.server.downstream.ProtocolServerFactory;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
@PRRequestListener(ServerStartupRequest.class)
public class ServerStartupHandler implements RequestHandler<ServerStartupRequest, ServerStartupData> {
    private final GameServerManager gameServerManager = INSTANCE.getGameServerManager();

    @Override
    public CompletableFuture<ServerStartupData> handle(ServerStartupRequest event) {
        final var backendServer = ProtocolServerFactory.fromProtocol(event.getServerData(), GameServerStatus.AVAILABLE);
        gameServerManager.add(backendServer);

        return CompletableFuture.completedFuture(
                new ServerStartupData(true,
                                INSTANCE.getAuctionHouseManager().snapshot(),
                                INSTANCE.getAuctionHistoryManager().snapshot(),
                                INSTANCE.getGlobalBoosterManager().snapshot()
                        )
        );
    }
}
