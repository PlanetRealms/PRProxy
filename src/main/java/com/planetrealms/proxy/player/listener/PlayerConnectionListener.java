package com.planetrealms.proxy.player.listener;

import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.connection.*;
import com.planetrealms.proxy.connection.queue.priority.QueuePriorityResolver;
import com.planetrealms.proxy.connection.queue.QueueStatusRenderer;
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

import java.util.Objects;
import java.util.Optional;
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
    private final QueuePriorityResolver queuePriorityResolver = INSTANCE.getQueuePriorityResolver();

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

        final RegisteredServer previousServer = event.getPreviousServer();

        final PRProxyPlayer proxyPlayer = this.proxyPlayerManager.getFromCache(playerId);

        final String targetServer = event.getOriginalServer().getServerInfo().getName();
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Player " + event.getPlayer().getUsername() + " is connecting to server " + targetServer
        );

        if (targetServer.equals(PRConfig.LIMBO_ID.get())) {
            new QueueStatusRenderer().showEnteredLimbo(player);
            continuation.resume();
            return;
        }

        var serverData = backendServerManager.get(targetServer);
        if (serverData == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "No backend metadata for target server " + targetServer
                            + " on connect for " + event.getPlayer().getUsername()
            );
            event.setResult(ServerPreConnectEvent.ServerResult.denied());
            continuation.resume();
            return;
        }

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
                                    "Handling server connect event for " + event.getPlayer().getUsername()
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
                        throw new RuntimeException("Failed to load player data for " + player.getUsername());

                    return this.handlePlanetLogic(proxyPlayer);
                })
                .thenAccept(result -> {
                            if (!initialJoin) {
                                DEBUG_LOGGER.info(
                                        DebugSourceImpl.PLAYER_CONNECTION,
                                        "Posting player switch server event for " + player.getUsername() + " from " + previousServer.getServerInfo().getName() + " to " + targetServer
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
                                    "Successfully loaded player data and planet data for " + player.getUsername() + ". Continuing connection."
                            );
                            continuation.resume();
                        }
                )
                .exceptionally(ex -> {
                    DEBUG_LOGGER.error(
                            DebugSourceImpl.PLAYER_CONNECTION,
                            "Failed to load player data for " + player.getUsername() + ". Continuing connection."
                    );
                    event.setResult(ServerPreConnectEvent.ServerResult.denied());
                    continuation.resume();
                    DEBUG_LOGGER.info(
                            DebugSourceImpl.QUEUE,
                            "Gameplay/planet loading failed for " + player.getUniqueId()
                                    + "; keeping player queued and in Limbo"
                    );
                    INSTANCE.getQueueReleaseTask().requestRelease(
                            "gameplay connection failed for " + player.getUniqueId()
                    );
                    return null;
                });
    }

    private CompletableFuture<Void> handleSourceRelease(Player player, boolean initialJoin) {
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Handling source release event for " + player.getUsername()
        );
        return player.getCurrentServer()
                .map(server -> {
                    if (server.getServerInfo().getName().equalsIgnoreCase(PRConfig.LIMBO_ID.get()))
                        return CompletableFuture.completedFuture((Void) null); // No need to unload from Limbo

                    // Tell the OLD server to save the player
                    return INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                            .postToServerAndWaitForResponse(
                                    new DownstreamPlayerUnloadRequestEvent(player.getUniqueId(), !initialJoin),
                                    server.getServerInfo().getName()
                            )
                            .thenApply(v -> (Void) null);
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
            final Optional<RegisteredServer> bestServer = this.backendServerManager.findBestServer(proxyPlayer, BackendServerType.PLANETS);
            if (bestServer.isEmpty())
                return CompletableFuture.failedFuture(
                        new RuntimeException("No planet server available to load planet " + planetId + " for player " + proxyPlayer.getPlayerId())
                );

            serverId = bestServer.get().getServerInfo().getName();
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
                .thenApply(res -> null);
    }


    @Subscribe
    public void onChooseInitial(PlayerChooseInitialServerEvent event) {
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Handling choose initial server event for "
                        + event.getPlayer().getUsername()
        );

        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        String username = player.getUsername();

        PRProxyPlayer proxyPlayer =
                this.proxyPlayerManager.getFromCache(playerId);

        if (proxyPlayer == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_DATA,
                    "Unable to find player data for "
                            + username
                            + ". Please report this error!"
            );
            return;
        }

        BackendServerType targetType = proxyPlayer.getLastServerType() != null
                ? BackendServerType.getServerType(proxyPlayer.getLastServerType())
                : null;

        if (Objects.equals(targetType, BackendServerType.LIMBO)) {
            targetType = BackendServerType.LOBBY;

            DEBUG_LOGGER.info(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player " + username
                            + " has no valid last server type; "
                            + "defaulting to LOBBY"
            );
        }

        if (proxyPlayer.teleportToLobbyOnJoin()) {
            targetType = BackendServerType.LOBBY;

            DEBUG_LOGGER.info(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player " + username
                            + " is configured to teleport to LOBBY"
            );
        }

        final int priority = this.queuePriorityResolver.resolve(proxyPlayer);

        /*
         * This call uses findInitialServer(...).
         *
         * Therefore:
         * - servers below their own soft-cap may be returned;
         * - servers at or above their own soft-cap are ignored;
         * - if every server is at or above its soft-cap, the result is empty.
         */
        Optional<RegisteredServer> target =
                this.connectionRouter.chooseInitialServer(
                        proxyPlayer,
                        targetType
                );

        if (target.isPresent()) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Choosing initial server for player "
                            + username
                            + ": "
                            + target.get().getServerInfo().getName()
            );

            event.setInitialServer(target.get());
            return;
        }

        /*
         * No social backend is below its individual soft-cap.
         * This is the only path that queues a new network join.
         */
        this.connectionRouter.queue(
                proxyPlayer,
                targetType,
                priority
        );

        Optional<RegisteredServer> limbo =
                this.backendServerManager.findBestServer(
                        proxyPlayer,
                        BackendServerType.LIMBO
                );

        DEBUG_LOGGER.info(
                DebugSourceImpl.QUEUE,
                "All social servers are at or above their soft-cap "
                        + "for " + username
                        + "; sending player to Limbo and queueing "
                        + "for " + targetType
        );

        event.setInitialServer(limbo.orElse(null));
    }

    @Subscribe
    public void onNetworkQuit(DisconnectEvent event) {
        DEBUG_LOGGER.info(DebugSourceImpl.PLAYER_CONNECTION, "Handling disconnect event for " + event.getPlayer().getUsername());
        final Player player = event.getPlayer();

        this.proxyPlayerManager.sendDisconnectEvent(player);
    }
}
