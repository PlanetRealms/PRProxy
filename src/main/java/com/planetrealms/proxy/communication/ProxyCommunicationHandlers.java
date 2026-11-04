package com.planetrealms.proxy.communication;

import com.planetrealms.protocol.communication.ProxyCommunicator;
import com.planetrealms.protocol.communication.auction.*;
import com.planetrealms.protocol.communication.booster.*;
import com.planetrealms.protocol.communication.planet.*;
import com.planetrealms.protocol.communication.player.*;
import com.planetrealms.protocol.communication.player.connection.*;
import com.planetrealms.protocol.communication.server.*;
import com.planetrealms.protocol.communication.trade.*;
import com.planetrealms.proxy.auction.listener.*;
import com.planetrealms.proxy.booster.listener.*;
import com.planetrealms.proxy.planet.listener.*;
import com.planetrealms.proxy.player.listener.*;
import com.planetrealms.proxy.player.connection.listener.PlayerDirectConnectServerHandler;
import com.planetrealms.proxy.player.connection.listener.PlayerRedirectRequestHandler;
import com.planetrealms.proxy.server.listener.*;
import com.planetrealms.proxy.trade.listener.*;
import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;

/**
 * The single registration point for distributed messages handled by the proxy.
 *
 * Unlike Velocity event listeners, network handlers are explicit and typed.
 * Each incoming RPC request has one handler, and notifications do not return results.
 */
@UtilityClass
public class ProxyCommunicationHandlers {

    public static void register(@NotNull ProxyCommunicator communication) {
        // Backend -> proxy notifications.
        communication.onFromBackend(PlanetCreatedNotification.class, new PlanetCreateHandler()::handle);
        communication.onFromBackend(PlanetLoadedNotification.class, new PlanetLoadHandler()::handle);
        communication.onFromBackend(PlanetShutdownNotification.class, new PlanetShutdownHandler()::handle);
        communication.onFromBackend(PlanetUpdatedNotification.class, new PlanetUpdateHandler()::handle);

        communication.onFromBackend(PlayerBroadcastNotification.class, new PlayerBroadcastHandler()::handle);
        communication.onFromBackend(PlayerPlanetIdChangedNotification.class, new PlayerPlanetIdChangeHandler()::handle);
        communication.onFromBackend(PlayerPlaySoundNotification.class, new PlayerPlaySoundHandler()::handle);
        communication.onFromBackend(PlayerPurgeNotification.class, new PlayerPurgeHandler()::handle);
        communication.onFromBackend(PlayerSendMessageNotification.class, new PlayerSendMessageHandler()::handle);
        communication.onFromBackend(PlayerDirectConnectNotification.class, new PlayerDirectConnectServerHandler()::handle);

        communication.onFromBackend(ServerPingResponseNotification.class, new ServerPingResponseHandler()::handle);
        communication.onFromBackend(ServerShutdownNotification.class, new ServerShutdownHandler()::handle);

        // Backend -> proxy RPC requests. Return values are typed, never RPCResponse wrappers.
        communication.handleFromBackend(AuctionExpiredItemsClaimRequest.class, new AuctionExpiredItemsClaimHandler()::handle);
        communication.handleFromBackend(AuctionListingCreateRequest.class, new AuctionListingCreateHandler()::handle);
        communication.handleFromBackend(AuctionListingPurchaseRequest.class, new AuctionListingPurchaseHandler()::handle);
        communication.handleFromBackend(AuctionListingRemoveRequest.class, new AuctionListingRemoveHandler()::handle);

        communication.handleFromBackend(GlobalBoosterAddRequest.class, new GlobalBoosterAddHandler()::handle);
        communication.handleFromBackend(GlobalBoosterRemoveRequest.class, new GlobalBoosterRemoveHandler()::handle);

        communication.handleFromBackend(PlayerRedirectRequest.class, new PlayerRedirectRequestHandler()::handle);
        communication.handleFromBackend(ServerStartupRequest.class, new ServerStartupHandler()::handle);

        communication.handleFromBackend(PlayerTradeCancelRequest.class, new PlayerTradeCancelHandler()::handle);
        communication.handleFromBackend(PlayerTradeMutationRequest.class, new PlayerTradeMutationHandler()::handle);
        communication.handleFromBackend(PlayerTradeStartRequest.class, new PlayerTradeStartHandler()::handle);
    }
}
