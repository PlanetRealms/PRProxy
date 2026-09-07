package com.planetrealms.proxy.player.listener;

import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.connection.*;
import com.planetrealms.proxy.server.BackendServerType;
import com.velocitypowered.api.event.Continuation;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.player.PlayerChooseInitialServerEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.scheduler.Scheduler;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.annotation.PRListener;
import com.planetrealms.protocol.event.planet.DownstreamPlanetRequestLoadEvent;
import com.planetrealms.protocol.event.player.connection.*;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.ProtocolEventBusType;
import com.planetrealms.proxy.planet.ProxyPlanetManager;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import com.planetrealms.proxy.server.BackendServerManager;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRListener
public class PlayerConnectionListener {
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();
    private final PRProxyPlayerManager proxyPlayerManager = INSTANCE.getProxyPlayerManager();
    private final ProxyPlanetManager proxyPlanetManager = INSTANCE.getProxyPlanetManager();
    private final Scheduler scheduler = INSTANCE.getServer().getScheduler();
    private final ConnectionRouter connectionRouter = INSTANCE.getConnectionRouter();

    @Subscribe
    public void onPlayerLogin(LoginEvent event, Continuation continuation) {
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Handling login event for " + event.getPlayer().getUsername()
        );
        this.scheduler.buildTask(INSTANCE, () -> {
                    try {
                        final Player player = event.getPlayer();
                        final UUID playerId = player.getUniqueId();
                        // this will also preload the player data
                        PRProxyPlayer PRPlayer = this.proxyPlayerManager.get(playerId, true);

                        // if the player is not in the database, create a new PRProxyPlayer instance
                        if (PRPlayer == null) {
                            PRPlayer = new PRProxyPlayer(playerId);
                            this.proxyPlayerManager.add(playerId, PRPlayer);
                        }

                        continuation.resume();
                    } catch (Exception ex) {
                        continuation.resumeWithException(ex);
                    }
                })
                .schedule();
    }

    @Subscribe
    public void onServerConnect(ServerPreConnectEvent event, Continuation continuation) {
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Handling server pre connect event for " + event.getPlayer().getUsername()
        );
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        final String playerName = player.getUsername();

        final RegisteredServer previousServer = event.getPreviousServer();

        final PRProxyPlayer proxyPlayer = this.proxyPlayerManager.getFromCache(playerId);
        if (proxyPlayer == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_DATA,
                    "Unable to find player data for "
                            + playerName
                            + ". Please report this error!"
            );
            event.setResult(ServerPreConnectEvent.ServerResult.denied());
            continuation.resume();
            return;
        }

        final String targetServer = event.getOriginalServer().getServerInfo().getName();
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Player " + playerName + " is connecting to server " + targetServer
        );

        if (targetServer.equals(PRConfig.AUTH_SERVER.get())) {
            continuation.resume();
            return;
        }

        if (targetServer.equals(PRConfig.QUEUE_SERVER.get())) {
            this.handleInitialJoinAfterAuth(proxyPlayer, event, continuation);
            return;
        }

        var serverData = backendServerManager.get(targetServer);
        if (serverData == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "No backend metadata for target server " + targetServer
                            + " on connect for " + playerName
            );
            event.setResult(ServerPreConnectEvent.ServerResult.denied());
            continuation.resume();
            return;
        }

        // FIXME not set on initial?
        final ProtocolServerType serverType = serverData.serverType();
        proxyPlayer.setLastServerType(serverType);

        final boolean initialJoin = previousServer == null;
        // This handles a strict sequence.
        // 1. Release Player from Previous Server (skipped if no previous server is found)
        // 2. Load Player Data
        // 3. Load Planet Data and make sure a planet server is hosting it
        // 4. Continue Login
        // This guarantees all data is loaded.
        this.handleSourceRelease(player, initialJoin)
                .thenCompose(ignored -> {
                            DEBUG_LOGGER.info(
                                    DebugSourceImpl.PLAYER_CONNECTION,
                                    "Handling server connect event for " + playerName
                            );
                            return INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                                    .postToServerAndWaitForResponse(
                                            new DownstreamPlayerLoadRequestEvent(playerId, initialJoin),
                                            targetServer
                                    );
                        }
                )
                .thenCompose(result -> {
                    if (!result)
                        throw new RuntimeException("Failed to load player data for " + playerName);

                    return this.handlePlanetLogic(proxyPlayer);
                })
                .thenAccept(_ -> {
                            if (!initialJoin) {
                                DEBUG_LOGGER.info(
                                        DebugSourceImpl.PLAYER_CONNECTION,
                                        "Posting player switch server event for " + playerName + " from " + previousServer.getServerInfo().getName() + " to " + targetServer
                                );
                                INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                                        .post(
                                                new DownstreamPlayerSwitchServerEvent(
                                                        playerId,
                                                        previousServer.getServerInfo().getName(),
                                                        targetServer
                                                )
                                        );
                            }

                            DEBUG_LOGGER.info(
                                    DebugSourceImpl.PLAYER_CONNECTION,
                                    "Successfully loaded player data and planet data for " + playerName + ". Continuing connection."
                            );
                            continuation.resume();
                        }
                )
                .exceptionally(ex -> {
                    DEBUG_LOGGER.error(
                            DebugSourceImpl.PLAYER_CONNECTION,
                            "Failed to load player data for " + playerName + ". Cancelling connection.",
                            ex
                    );
                    event.setResult(ServerPreConnectEvent.ServerResult.denied());
                    continuation.resume();
                    return null;
                });
    }


    /**
     * This is done because the {@link PlayerChooseInitialServerEvent} event is actually handled by VeloAuth and only when that plugin
     * forwards the player from the auth server to {@link BackendServerType#QUEUE} we should recognize it as initial join and handle it accordingly.
     * That can mean putting the player on the game server or keep them in queue.
     */
    private void handleInitialJoinAfterAuth(PRProxyPlayer proxyPlayer, ServerPreConnectEvent event, Continuation continuation) {
        BackendServerType targetType = proxyPlayer.getLastServerType() != null
                ? BackendServerType.getServerType(proxyPlayer.getLastServerType())
                : null;
        final String playerName = event.getPlayer().getUsername();

        if (targetType == null || proxyPlayer.teleportToLobbyOnJoin()) {
            targetType = BackendServerType.LOBBY;

            DEBUG_LOGGER.info(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player " + playerName
                            + " is configured to teleport to LOBBY"
            );
        }

        final RegisteredServer target = this.connectionRouter.chooseInitialServer(proxyPlayer, targetType);

        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Player " + playerName
                        + " will be sent to server "
                        + (target != null ? target.getServerInfo().getName() : "null")
        );
        event.setResult(target != null ? ServerPreConnectEvent.ServerResult.allowed(target) : ServerPreConnectEvent.ServerResult.denied());
        continuation.resume();
    }

    private CompletableFuture<Void> handleSourceRelease(Player player, boolean initialJoin) {
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Handling source release event for " + player.getUsername()
        );
        return player.getCurrentServer()
                .map(server -> {
                    if (!BackendServerType.GAME_SERVERS.contains(BackendServerType.getServerType(backendServerManager.get(server.getServerInfo().getName()).serverType())))
                        return CompletableFuture.completedFuture((Void) null); // No need to unload from limbo servers

                    // Tell the OLD server to save the player
                    return INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                            .postToServerAndWaitForResponse(
                                    new DownstreamPlayerUnloadRequestEvent(player.getUniqueId(), !initialJoin),
                                    server.getServerInfo().getName()
                            )
                            .thenApply(_ -> (Void) null);
                })
                .orElse(CompletableFuture.completedFuture(null)); // Initial join path
    }

    private CompletableFuture<Void> handlePlanetLogic(PRProxyPlayer proxyPlayer) {
        final UUID planetId = proxyPlayer.getPlanetId();
        System.out.println("PLANET ID = " + planetId);

        // If no planet is needed, complete immediately
        if (planetId == null)
            return CompletableFuture.completedFuture(null);

        String serverId = this.proxyPlanetManager.getServerByPlanetId(planetId);
        if (serverId == null) {
            final RegisteredServer bestServer = this.backendServerManager.findBestServer(proxyPlayer, BackendServerType.PLANETS);
            if (bestServer == null)
                return CompletableFuture.failedFuture(
                        new RuntimeException("No planet server available to load planet " + planetId + " for player " + proxyPlayer.getPlayerId())
                );

            serverId = bestServer.getServerInfo().getName();
        }

        if (serverId == null)
            return CompletableFuture.failedFuture(
                    new RuntimeException("No planet server available to load planet " + planetId + " for player " + proxyPlayer.getPlayerId())
            );

        System.out.println("Calling planet load to " + serverId);
        return INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                .postToServerAndWaitForResponse(
                        new DownstreamPlanetRequestLoadEvent(planetId, proxyPlayer.getPlayerId()),
                        serverId
                )
                .thenApply(_ -> null);
    }

    @Subscribe
    public void onNetworkQuit(DisconnectEvent event) {
        DEBUG_LOGGER.info(DebugSourceImpl.PLAYER_CONNECTION, "Handling disconnect event for " + event.getPlayer().getUsername());
        final Player player = event.getPlayer();

        this.proxyPlayerManager.sendDisconnectEvent(player);
    }
}
