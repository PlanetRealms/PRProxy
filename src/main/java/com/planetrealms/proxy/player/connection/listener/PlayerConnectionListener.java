package com.planetrealms.proxy.player.connection.listener;

import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.protocol.event.planet.UpstreamPlanetLoadEvent;
import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.player.connection.PlayerConnectionRouter;
import com.planetrealms.proxy.player.connection.queue.PlayerConnectionQueueManager;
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
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.scheduler.Scheduler;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.annotation.PRListener;
import com.planetrealms.protocol.event.planet.DownstreamPlanetRequestLoadEvent;
import com.planetrealms.protocol.event.player.connection.*;
import com.planetrealms.proxy.ProtocolEventBusType;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRListener
public class PlayerConnectionListener {
    private final GameServerManager gameServerManager = INSTANCE.getGameServerManager();
    private final PRProxyPlayerManager proxyPlayerManager = INSTANCE.getProxyPlayerManager();
    private final Scheduler scheduler = INSTANCE.getServer().getScheduler();
    private final PlayerConnectionRouter playerConnectionRouter = INSTANCE.getPlayerConnectionRouter();
    private final PlayerConnectionQueueManager playerConnectionQueueManager = INSTANCE.getPlayerConnectionQueueManager();

    @Subscribe
    public void onPlayerLogin(LoginEvent event, Continuation continuation) {
        DEBUG_LOGGER.debug(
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
        DEBUG_LOGGER.debug(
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
        if (!(reason.contains("closed") || reason.contains("full") || reason.contains("maintenance") || reason.contains("shutdown") || reason.contains("restart") || reason.contains("shutting") || reason.contains("reboot"))) {
            DEBUG_LOGGER.debug(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player " + playerName + " was most likely kicked from server for a valid reason. Not redirecting them to the queue. "
                            + "Kick reason: " + reason
            );
            continuation.resume();
            return;
        }

        final RegisteredServer server = event.getServer();
        final String serverName = server.getServerInfo().getName();

        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Player " + playerName + " was kicked from server " + serverName + " most likely for internal failure with reason: " + reason
                        + ". Attempting to redirect them to another server."
        );

        final PRProxyPlayer proxyPlayer = this.proxyPlayerManager.getFromCache(playerId);
        if (proxyPlayer == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_CONNECTION,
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
        final GameServer gameServer = gameServerManager.get(serverName);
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
                            "Redirecting kicked player " + playerName + " to server " + newServer.getServerInfo().getName() + " after a kick from server " + serverName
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
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Unable to find a new server of the same type for player " + playerName + " after a kick from server " + serverName
                        + ". Attempting to send them to the queue server."
        );
        final GameServerType serverType = proxyPlayer.getLastServerType() != null ? proxyPlayer.getLastServerType() : GameServerType.LOBBY;
        this.playerConnectionQueueManager.queue(proxyPlayer, serverType)
                .ifPresentOrElse(queueServer -> {
                            DEBUG_LOGGER.info(
                                    DebugSourceImpl.PLAYER_CONNECTION,
                                    "Sending player " + playerName + " to queue server " + queueServer.getServerInfo().getName() + " after a kick from server " + serverName
                            );
                            event.setResult(KickedFromServerEvent.RedirectPlayer.create(queueServer, originalReason));
                        }, () -> {
                            DEBUG_LOGGER.error(
                                    DebugSourceImpl.PLAYER_CONNECTION,
                                    "Queue server " + PRConfig.QUEUE_SERVER.get() + " is not registered. Cannot send player " + playerName + " to queue after a kick from server " + serverName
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
        DEBUG_LOGGER.debug(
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
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Unable to find player data for "
                            + playerName
                            + ". Please report this error!"
            );
            event.setResult(ServerResult.denied());
            continuation.resume();
            return;
        }

        String targetServer = event.getOriginalServer().getServerInfo().getName();
        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Player " + playerName + " is connecting to server " + targetServer
        );

        if (targetServer.equals(PRConfig.AUTH_SERVER.get())) {
            continuation.resume();
            return;
        }

        if (targetServer.equals(PRConfig.QUEUE_SERVER.get())) {
            targetServer = this.handleInitialJoinAfterAuth(proxyPlayer, event, continuation);
            // player will be sent to the queue server, we don't need to continue with the rest of the logic
            if (targetServer == null)
                return;
        }

        final var serverData = gameServerManager.get(targetServer);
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

        // If the player is coming for the first time or from the queue server, we consider it an initial join. Otherwise, it's a server switch.
        final boolean initialJoin = previousServer == null || previousServer.getServerInfo().getName().equals(PRConfig.QUEUE_SERVER.get());

        final String finalTargetServer = serverData.getServerId();

        // This handles a strict sequence.
        // 1. Release Player from Previous Server (skipped if no previous server is found)
        // 2. Load Player Data
        // 3. Load Planet Data and make sure a planet server is hosting it
        // 4. Continue Login
        // This guarantees all data is loaded.
        this.handlePlayerDataHandover(player, initialJoin)
                .thenCompose(ignored -> {
                            DEBUG_LOGGER.debug(
                                    DebugSourceImpl.PLAYER_CONNECTION,
                                    "Posting player load request event for " + playerName + " to server " + finalTargetServer
                            );
                            return INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                                    .postToServerAndWaitForResponse(
                                            new DownstreamPlayerLoadRequestEvent(playerId, initialJoin),
                                            finalTargetServer
                                    );
                        }
                )
                .thenCompose(result -> {
                    if (!result)
                        throw new RuntimeException("Failed to load player data for " + playerName);

                    DEBUG_LOGGER.debug(
                            DebugSourceImpl.PLAYER_CONNECTION,
                            "Successfully loaded player data for " + playerName + ". Now handling planet logic."
                    );
                    return this.handlePlanetDataHandover(proxyPlayer);
                })
                .thenAccept(_ -> {
                            DEBUG_LOGGER.debug(
                                    DebugSourceImpl.PLAYER_CONNECTION,
                                    "Successfully loaded planet data for " + playerName + ". Now continuing connection."
                            );
                            if (!initialJoin) {
                                DEBUG_LOGGER.debug(
                                        DebugSourceImpl.PLAYER_CONNECTION,
                                        "Posting player switch server event for " + playerName + " from " + previousServer.getServerInfo().getName() + " to " + finalTargetServer
                                );
                                INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                                        .post(
                                                new DownstreamPlayerSwitchServerEvent(
                                                        playerId,
                                                        previousServer.getServerInfo().getName(),
                                                        finalTargetServer
                                                )
                                        );
                            }

                            final RegisteredServer registeredServer = serverData.getRegisteredServer().orElse(null);
                            if (registeredServer == null) {
                                DEBUG_LOGGER.error(
                                        DebugSourceImpl.PLAYER_CONNECTION,
                                        "No registered server found for target server " + finalTargetServer
                                                + " on connect for " + playerName
                                );
                                event.setResult(ServerResult.denied());
                                continuation.resume();
                                return;
                            }

                            event.setResult(ServerResult.allowed(registeredServer));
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
     *
     * @return server id of the game server the player should be sent to, or null if the player should be sent to the queue server
     */
    private @Nullable String handleInitialJoinAfterAuth(PRProxyPlayer player, ServerPreConnectEvent event, Continuation continuation) {
        final String playerName = event.getPlayer().getUsername();

        final GameServerType targetType = player.teleportToLobbyOnJoin()
                ? GameServerType.LOBBY
                : player.getLastServerType() != null ? player.getLastServerType() : GameServerType.LOBBY;

        final GameServer server = this.playerConnectionRouter.chooseInitialServer(player, targetType);
        if (server == null) {
            DEBUG_LOGGER.warn(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "No initial server available for player " + playerName
                            + " of type " + targetType + ". Player should enter the queue."
            );

            this.playerConnectionQueueManager.queue(player, targetType)
                    .ifPresentOrElse(
                            queueServer -> event.setResult(ServerResult.allowed(queueServer)),
                            () -> event.setResult(ServerResult.denied())
                    );

            continuation.resume();
            return null;
        }

        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Player " + playerName
                        + " will be sent to server "
                        + server
        );

        return server.getServerId();
    }

    private CompletableFuture<Void> handlePlayerDataHandover(Player player, boolean initialJoin) {
        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Handling player data handover for " + player.getUsername() + ". Initial join: " + initialJoin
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

    private CompletableFuture<UpstreamPlanetLoadEvent> handlePlanetDataHandover(PRProxyPlayer proxyPlayer) {
        final UUID planetId = proxyPlayer.getPlanetId();

        // If no planet is needed, complete immediately
        if (planetId == null)
            return CompletableFuture.completedFuture(null);

        final GameServer bestServer = this.playerConnectionRouter.chooseServer(proxyPlayer, GameServerType.PLANETS);
        if (bestServer == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "No planet server available to load planet " + planetId + " for player " + proxyPlayer.getPlayerId()
            );
            return CompletableFuture.failedFuture(
                    new RuntimeException("No planet server available to load planet " + planetId + " for player " + proxyPlayer.getPlayerId())
            );
        }

        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Loading planet " + planetId + " for player " + proxyPlayer.getPlayerId() + " on server " + bestServer.getServerId()
        );
        return INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                .postToServerAndWaitForResponse(
                        new DownstreamPlanetRequestLoadEvent(planetId, proxyPlayer.getPlayerId()),
                        bestServer.getServerId()
                );
    }

    @Subscribe
    public void onNetworkQuit(DisconnectEvent event) {
        DEBUG_LOGGER.debug(DebugSourceImpl.PLAYER_CONNECTION, "Handling disconnect event for " + event.getPlayer().getUsername());
        final Player player = event.getPlayer();

        if (this.proxyPlayerManager.getFromCache(player) == null) {
            DEBUG_LOGGER.warn(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player " + player.getUniqueId() + " disconnected but was not found in the cache. This may indicate a bug or an unexpected state."
            );
            return;
        }

        final UUID playerId = player.getUniqueId();
        final Optional<ServerConnection> currentServer = player.getCurrentServer();
        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Player " + playerId + " disconnected. Current server: " + (currentServer.isPresent() ? currentServer.get().getServerInfo().getName() : "null")
        );
        if (currentServer.isEmpty()) {
            DEBUG_LOGGER.warn(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player " + playerId + " disconnected but was not connected to any server. Unloading player data."
            );
            this.proxyPlayerManager.unloadPlayer(playerId, null, null);
            return; // no server found, probably crashed or closed
        }

        final String serverName = currentServer.get().getServerInfo().getName();
        final GameServer gameServer = gameServerManager.get(serverName);
        // only game server load player data in any way. Other servers won't even have the tools to answer the request, so we don't want to send it to them.
        if (gameServer != null) {
            DEBUG_LOGGER.debug(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Sending unload request for player " + playerId + " to server " + serverName
            );
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                    .postToServerAndWaitForResponse(
                            new DownstreamPlayerUnloadRequestEvent(playerId, false),
                            currentServer.get().getServerInfo().getName()
                    )
                    .thenAccept(response -> {
                        DEBUG_LOGGER.debug(
                                DebugSourceImpl.PLAYER_CONNECTION,
                                "Received unload response for player " + playerId + " from server " + serverName + ". Last planet ID: " + response.getLastPlanetId()
                        );
                        this.proxyPlayerManager.unloadPlayer(playerId, gameServer, response.getLastPlanetId());
                    })
                    .exceptionally(ex -> {
                        DEBUG_LOGGER.error(
                                DebugSourceImpl.PLAYER_CONNECTION,
                                "An error occurred while unloading player: " + ex);
                        return null;
                    });
        }

        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Posting disconnect event for player " + playerId + " to the event bus."
        );
        INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).post(new DownstreamPlayerDisconnectEvent(playerId, player.getUsername()));
    }
}
