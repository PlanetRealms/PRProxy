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
import gg.mylittleplanet.protocol.event.ProtocolEventBus;
import gg.mylittleplanet.protocol.event.player.connection.DownstreamPlayerPreConnectEvent;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import gg.mylittleplanet.proxy.core.ProtocolEventBusType;
import gg.mylittleplanet.proxy.core.annotations.MLPListener;
import gg.mylittleplanet.proxy.player.MLPProxyPlayer;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import gg.mylittleplanet.proxy.redirect.RedirectedPlayerManager;
import gg.mylittleplanet.proxy.server.BackendServerManager;

import java.util.Optional;
import java.util.UUID;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;
import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPListener
public class UpstreamPlayerConnectionListener {
    private final RedirectedPlayerManager redirectedPlayerManager = INSTANCE.getRedirectedPlayerManager();
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();
    private final MLPProxyPlayerManager proxyPlayerManager = INSTANCE.getProxyPlayerManager();
    private final Scheduler scheduler = INSTANCE.getProxy().getScheduler();

    @Subscribe
    public void onPlayerLogin(LoginEvent event, Continuation continuation) {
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
    public void onServerConnect(ServerPreConnectEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        final String username = player.getUsername();

        final RegisteredServer previousServer = event.getPreviousServer();
        final ProtocolEventBus bus = INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK);

        String targetServer = event.getOriginalServer().getServerInfo().getName();
        if (previousServer != null) {
            if (this.redirectedPlayerManager.has(playerId)) {
                final ProtocolServerType serverType = this.redirectedPlayerManager.get(playerId);
                // Redirect the player to the same server type. If they were in the nether, redirect them to another nether.
                // The redirected player manager can also return a LOBBY fallback in case there's no server available.
                // In case both the previous server type and lobby are unavailable, this will result in a denied response, kicking the player.
                final Optional<RegisteredServer> server = this.backendServerManager.findBestServer(player, serverType);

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

        if (targetServer == null) return;

        final MLPProxyPlayer proxyPlayer = this.proxyPlayerManager.getFromCache(playerId);
        proxyPlayer.setLastServerType(this.backendServerManager.get(targetServer).serverType());

        final String previousServerName = previousServer == null ?
                null :
                previousServer.getServerInfo().getName();

        bus.post(new DownstreamPlayerPreConnectEvent(playerId, username, previousServerName, targetServer));
    }

    @Subscribe
    public void onChooseInitial(PlayerChooseInitialServerEvent event) {
        final Player player = event.getPlayer();
        final String username = player.getUsername();

        final MLPProxyPlayer proxyPlayer = this.proxyPlayerManager.get(player);
        if (proxyPlayer == null) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.PLAYER_DATA,
                    "Unable to find player data for " + username + ". Please report this error!"
            );
            return;
        }

        ProtocolServerType lastServerType = proxyPlayer.getLastServerType();
        if (proxyPlayer.isTeleportToLobby())
            lastServerType = ProtocolServerType.LOBBY;

        final Optional<RegisteredServer> server = this.backendServerManager.findBestServer(player, lastServerType);
        event.setInitialServer(server.orElse(null));
    }

    @Subscribe
    public void onNetworkQuit(DisconnectEvent event) {
        final Player player = event.getPlayer();

        this.proxyPlayerManager.sendDisconnectEvent(player);
    }
}
