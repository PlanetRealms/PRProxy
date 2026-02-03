package gg.mylittleplanet.proxy.player.listener;

import com.velocitypowered.api.event.Continuation;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.player.PlayerChooseInitialServerEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.scheduler.Scheduler;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.protocol.event.planet.DownstreamPlanetRequestLoadEvent;
import gg.mylittleplanet.protocol.event.planet.UpstreamPlanetLoadEvent;
import gg.mylittleplanet.protocol.event.player.connection.*;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import gg.mylittleplanet.proxy.core.annotations.MLPListener;
import gg.mylittleplanet.proxy.planet.ProxyPlanetManager;
import gg.mylittleplanet.proxy.player.MLPProxyPlayer;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import gg.mylittleplanet.proxy.redirect.RedirectedPlayerManager;
import gg.mylittleplanet.proxy.server.BackendServerManager;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;
import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPListener
public class PlayerConnectionListener {
    private final RedirectedPlayerManager redirectedPlayerManager = INSTANCE.getRedirectedPlayerManager();
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();
    private final MLPProxyPlayerManager proxyPlayerManager = INSTANCE.getProxyPlayerManager();
    private final ProxyPlanetManager proxyPlanetManager = INSTANCE.getProxyPlanetManager();
    private final Scheduler scheduler = INSTANCE.getProxy().getScheduler();

    @Subscribe
    public void onPlayerLogin(LoginEvent event, Continuation continuation) {
        DEBUG_LOGGER.info(DebugSourceImpl.PLAYER_CONNECTION, "Handling login event for " + event.getPlayer().getUsername());
        this.scheduler.buildTask(INSTANCE, () -> {
                    try {
                        final Player player = event.getPlayer();
                        final UUID playerId = player.getUniqueId();
                        // this will also preload the player data
                        MLPProxyPlayer mlpPlayer = this.proxyPlayerManager.get(playerId, true);

                        // if the player is not in the database, create a new MLPProxyPlayer instance
                        if (mlpPlayer == null) {
                            mlpPlayer = new MLPProxyPlayer(playerId);
                            this.proxyPlayerManager.add(playerId, mlpPlayer);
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
        DEBUG_LOGGER.info(DebugSourceImpl.PLAYER_CONNECTION, "Handling server connect event for " + event.getPlayer().getUsername());
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        final String username = player.getUsername();

        final RegisteredServer previousServer = event.getPreviousServer();

        final MLPProxyPlayer proxyPlayer = this.proxyPlayerManager.getFromCache(playerId);

        final String originalServer = event.getOriginalServer().getServerInfo().getName();
        String targetServer = originalServer;
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Player " + username + " is connecting to server " + targetServer +
                        (previousServer != null ? " from " + previousServer.getServerInfo().getName() : " with no previous server")
        );

        if (previousServer != null) {
            if (this.redirectedPlayerManager.has(playerId)) {
                final ProtocolServerType serverType = this.redirectedPlayerManager.get(playerId);
                // Redirect the player to the same server type. If they were in the nether, redirect them to another nether.
                // The redirected player manager can also return a LOBBY fallback in case there's no server available.
                // In case both the previous server type and lobby are unavailable, this will result in a denied response, kicking the player.
                final Optional<RegisteredServer> server = this.backendServerManager.findBestServer(proxyPlayer, serverType);
                DEBUG_LOGGER.info(
                        DebugSourceImpl.PLAYER_CONNECTION,
                        "Redirecting player " + username + " to server " +
                                server.map(s -> s.getServerInfo().getName()).orElse("none") +
                                " of type " + serverType
                );

                event.setResult(server
                        .map(ServerPreConnectEvent.ServerResult::allowed)
                        .orElseGet(ServerPreConnectEvent.ServerResult::denied)
                );

                targetServer = server
                        .map(registeredServer -> registeredServer.getServerInfo().getName())
                        .orElse(null);

                this.redirectedPlayerManager.remove(playerId);
            }
        }

        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Connecting player " + username + " to server " + targetServer + " (original server: " + originalServer + ")"
        );

        if (targetServer == null) return;

        proxyPlayer.setLastServerType(this.backendServerManager.get(targetServer).serverType());

        final boolean initialJoin = previousServer == null;
        final String finalServer = targetServer;
        // This handles a strict sequence.
        // 1. Release Player from Previous Server (skipped if no previous server is found)
        // 2. Load Player Data
        // 3. Load Planet Data
        // 4. Continue Login
        // This guarantees all data is loaded.
        this.handleSourceRelease(player)
                .thenCompose(ignored ->
                        INSTANCE.getRpcManager().call(new DownstreamPlayerLoadRequestEvent(playerId, initialJoin), finalServer, UpstreamPlayerLoadedEvent.class)
                )
                .thenCompose(ignored ->
                        this.handlePlanetLogic(proxyPlayer)
                )
                .thenAccept(ignored ->
                        continuation.resume()
                )
                .exceptionally(ex -> {
                    DEBUG_LOGGER.error(DebugSourceImpl.PLAYER_CONNECTION, "Handover failed", ex);
                    continuation.resumeWithException(ex);
                    return null;
                });
    }

    private CompletableFuture<Void> handleSourceRelease(Player player) {
        return player.getCurrentServer()
                .map(server -> {
                    // Tell the OLD server to save the player
                    return INSTANCE.getRpcManager().call(
                                    new DownstreamPlayerUnloadRequestEvent(player.getUniqueId(), false),
                                    server.getServerInfo().getName(),
                                    UpstreamPlayerUnloadedEvent.class
                            )
                            .thenApply(v -> (Void) null);
                })
                .orElse(CompletableFuture.completedFuture(null)); // Initial join path
    }

    private CompletableFuture<Void> handlePlanetLogic(MLPProxyPlayer proxyPlayer) {
        final UUID planetId = proxyPlayer.getPlanetId();
        System.out.println(planetId);

        // If no planet is needed, complete immediately
        if (planetId == null)
            return CompletableFuture.completedFuture(null);

        String serverId = this.proxyPlanetManager.getServerByPlanetId(planetId);
        if (serverId == null) {
            final Optional<RegisteredServer> bestServer = this.backendServerManager.findBestServer(proxyPlayer, ProtocolServerType.PLANETS);
            if (bestServer.isPresent())
                serverId = bestServer.get().getServerInfo().getName();
        }

        if (serverId == null)
            throw new IllegalStateException("No planet server available");

        System.out.println("Calling planet load to " + serverId);
        return INSTANCE.getRpcManager()
                .call(
                        new DownstreamPlanetRequestLoadEvent(planetId, proxyPlayer.getPlayerId()),
                        serverId,
                        UpstreamPlanetLoadEvent.class
                )
                .thenApply(res -> (Void) null);
    }


    @Subscribe
    public void onChooseInitial(PlayerChooseInitialServerEvent event) {
        DEBUG_LOGGER.info(DebugSourceImpl.PLAYER_CONNECTION, "Handling choose initial server event for " + event.getPlayer().getUsername());
        final Player player = event.getPlayer();
        final String username = player.getUsername();

        final MLPProxyPlayer proxyPlayer = this.proxyPlayerManager.getFromCache(player);
        if (proxyPlayer == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_DATA,
                    "Unable to find player data for " + username + ". Please report this error!"
            );
            return;
        }

        ProtocolServerType lastServerType = proxyPlayer.getLastServerType();
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Last server type for player " + username + " is " + lastServerType
        );
        if (proxyPlayer.isTeleportToLobby()) {
            lastServerType = ProtocolServerType.LOBBY;
            DEBUG_LOGGER.info(
                    DebugSourceImpl.PLAYER_CONNECTION,
                    "Player " + username + " is set to teleport to lobby. Overriding last server type to LOBBY."
            );
        }

        final Optional<RegisteredServer> server = this.backendServerManager.findBestServer(proxyPlayer, lastServerType);
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Choosing initial server for player " + username + ": " +
                        server.map(s -> s.getServerInfo().getName()).orElse("NONE")
        );
        event.setInitialServer(server.orElse(null));
    }

    @Subscribe
    public void onNetworkQuit(DisconnectEvent event) {
        DEBUG_LOGGER.info(DebugSourceImpl.PLAYER_CONNECTION, "Handling disconnect event for " + event.getPlayer().getUsername());
        final Player player = event.getPlayer();

        this.proxyPlayerManager.sendDisconnectEvent(player);
    }
}
