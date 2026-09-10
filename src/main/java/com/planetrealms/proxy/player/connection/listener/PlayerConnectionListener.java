package com.planetrealms.proxy.player.connection.listener;

import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.player.connection.PlayerConnectionRouter;
import com.planetrealms.proxy.player.connection.queue.ServerQueueManager;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.planetrealms.proxy.server.downstream.GameServerType;
import com.velocitypowered.api.event.Continuation;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.player.KickedFromServerEvent;
import com.velocitypowered.api.event.player.PlayerChooseInitialServerEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent.ServerResult;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.scheduler.Scheduler;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.annotation.PRListener;
import com.planetrealms.protocol.event.planet.DownstreamPlanetRequestLoadEvent;
import com.planetrealms.protocol.event.player.connection.*;
import com.planetrealms.proxy.ProtocolEventBusType;
import com.planetrealms.proxy.planet.ProxyPlanetManager;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRListener
public class PlayerConnectionListener {
    private final GameServerManager gameServerManager = INSTANCE.getGameServerManager();
    private final PRProxyPlayerManager proxyPlayerManager = INSTANCE.getProxyPlayerManager();
    private final ProxyPlanetManager proxyPlanetManager = INSTANCE.getProxyPlanetManager();
    private final Scheduler scheduler = INSTANCE.getServer().getScheduler();
    private final PlayerConnectionRouter playerConnectionRouter = INSTANCE.getPlayerConnectionRouter();
    private final ServerQueueManager serverQueueManager = INSTANCE.getServerQueueManager();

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
                        PRProxyPlayer prPlayer = this.proxyPlayerManager.get(playerId, true);

                        // if the player is not in the database, create a new PRProxyPlayer instance
                        if (prPlayer == null) {
                            prPlayer = new PRProxyPlayer(playerId);
                            this.proxyPlayerManager.add(playerId, prPlayer);
                        }
                        
                        prPlayer.setPlayerName(player.getUsername());

                        continuation.resume();
                    } catch (Exception ex) {
                        continuation.resumeWithException(ex);
                    }
                })
                .schedule();
    }

    @Subscribe
    public void onPlayerKickFallback(KickedFromServerEvent event, Continuation continuation) {
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Handling kicked from server event for " + event.getPlayer().getUsername()
        );
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        final String playerName = player.getUsername();

        final Optional<Component> optReason = event.getServerKickReason();
        if (optReason.isEmpty()) return;

        final Component originalReason = optReason.get();
        final String reason = ColorUtils.stripColor(optReason.get()).toLowerCase();

        // Check if the reason doesn't contain any of the keywords that indicate a server issue and not a player being actually kicked for a valid reason
        // FIXME make sure these are not used in the pre-set ban messages
        if (!(reason.contains("closed") || reason.contains("full") || reason.contains("maintenance") || reason.contains("shutdown") || reason.contains("restart") || reason.contains("shutting") || reason.contains("reboot"))) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player " + playerName + " was most likely kicked from server for a valid reason. Not redirecting them to the queue."
            );
            continuation.resume();
            return;
        }

        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Player " + playerName + " was kicked from server for a server issue. Attempting to send them to the queue."
        );

        final PRProxyPlayer proxyPlayer = this.proxyPlayerManager.getFromCache(playerId);
        if (proxyPlayer == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_DATA,
                    "Unable to find player data for "
                            + playerName
                            + " while trying to redirect them after a kick"
            );
            event.setResult(KickedFromServerEvent.DisconnectPlayer.create(Component.text(
                    "An error occurred while trying to redirect you. Please try again later.",
                    NamedTextColor.RED
            )));
            continuation.resume();
            return;
        }

        // get the server the player was kicked from and check if it's a game server
        final RegisteredServer server = event.getServer();
        final GameServer gameServer = gameServerManager.get(server.getServerInfo().getName());
        // if we are able to find the game server, we can try to redirect the player to another server of the same type
        if (gameServer != null) {
            final GameServerType serverType = gameServer.getServerType();
            proxyPlayer.setLastServerType(serverType);

            // try to find a new server of the same type for the player
            final GameServer newGameServer = this.playerConnectionRouter.chooseServer(proxyPlayer, serverType, gameServer.getServerId());
            if (newGameServer != null) {
                final Optional<RegisteredServer> optNewServer = newGameServer.getRegisteredServer();
                // set the result to redirect the player to the new server with the original kick reason
                if (optNewServer.isPresent()) {
                    final RegisteredServer newServer = optNewServer.get();

                    DEBUG_LOGGER.info(
                            DebugSourceImpl.PLAYER_CONNECTION,
                            "Redirecting player " + playerName + " to server " + newServer.getServerInfo().getName()
                    );
                    event.setResult(KickedFromServerEvent.RedirectPlayer.create(newServer, originalReason));
                    continuation.resume();
                    return;
                }
            }
        }

        /*
         If we are unable to find a new server of the same type, we will try to send the player to the queue server
         and set their last server type to the type of the server they were kicked from, or to LOBBY if we can't determine it
        */
        final GameServerType serverType = proxyPlayer.getLastServerType() != null ? proxyPlayer.getLastServerType() : GameServerType.LOBBY;
        this.serverQueueManager.queue(proxyPlayer, serverType)
                .ifPresentOrElse(queueServer -> {
                            DEBUG_LOGGER.info(
                                    DebugSourceImpl.PLAYER_CONNECTION,
                                    "Sending player " + playerName + " to queue server " + queueServer.getServerInfo().getName() + " after a kick from server " + server.getServerInfo().getName()
                            );
                            event.setResult(KickedFromServerEvent.RedirectPlayer.create(queueServer, originalReason));
                        }, () -> {
                            DEBUG_LOGGER.error(
                                    DebugSourceImpl.PLAYER_CONNECTION,
                                    "Queue server " + PRConfig.QUEUE_SERVER.get() + " is not registered. Cannot send player " + playerName + " to queue after a kick from server " + server.getServerInfo().getName()
                            );
                            event.setResult(KickedFromServerEvent.DisconnectPlayer.create(Component.text(
                                    "An error occurred while trying to redirect you. Please try again later.",
                                    NamedTextColor.RED
                            )));
                        }
                );

        continuation.resume();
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
            event.setResult(ServerResult.denied());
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

        var serverData = gameServerManager.get(targetServer);
        if (serverData == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "No backend metadata for target server " + targetServer
                            + " on connect for " + playerName
            );
            event.setResult(ServerResult.denied());
            continuation.resume();
            return;
        }

        final GameServerType serverType = serverData.getServerType();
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
                    event.setResult(ServerResult.denied());
                    continuation.resume();
                    return null;
                });
    }


    /**
     * This is done because the {@link PlayerChooseInitialServerEvent} event is actually handled by VeloAuth and only when that plugin
     * forwards the player from the auth server to the queue server we should recognize it as initial join and handle it accordingly.
     * That can mean putting the player on the game server or keep them in queue.
     */
    private void handleInitialJoinAfterAuth(PRProxyPlayer player, ServerPreConnectEvent event, Continuation continuation) {
        final String playerName = event.getPlayer().getUsername();

        final GameServerType targetType = player.teleportToLobbyOnJoin()
                ? GameServerType.LOBBY
                : player.getLastServerType() != null ? player.getLastServerType() : GameServerType.LOBBY;

        final GameServer server = this.playerConnectionRouter.chooseInitialServer(player, targetType);
        if (server == null) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SERVER_ROUTING,
                    "No initial server available for player " + playerName
                            + " of type " + targetType + ". Player should enter the queue."
            );

            this.serverQueueManager.queue(player, targetType)
                    .ifPresentOrElse(
                            queueServer -> event.setResult(ServerResult.allowed(queueServer)),
                            () -> event.setResult(ServerResult.denied())
                    );

            continuation.resume();
            return;
        }

        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Player " + playerName
                        + " will be sent to server "
                        + server
        );

        final GameServerType serverType = server.getServerType();
        player.setLastServerType(serverType);

        event.setResult(server.getRegisteredServer()
                .map(ServerResult::allowed)
                .orElse(ServerResult.denied())
        );
        continuation.resume();
    }

    private CompletableFuture<Void> handleSourceRelease(Player player, boolean initialJoin) {
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Handling source release event for " + player.getUsername()
        );
        return player.getCurrentServer()
                .map(server -> {
                    if (gameServerManager.get(server.getServerInfo().getName()) == null)
                        return CompletableFuture.completedFuture((Void) null); // No need to unload from non game servers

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
            final GameServer bestServer = this.playerConnectionRouter.chooseServer(proxyPlayer, GameServerType.PLANETS);
            if (bestServer == null)
                return CompletableFuture.failedFuture(
                        new RuntimeException("No planet server available to load planet " + planetId + " for player " + proxyPlayer.getPlayerId())
                );

            serverId = bestServer.getServerId();
        }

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
