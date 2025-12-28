package gg.mylittleplanet.proxy.skyblock.listener;

import com.velocitypowered.api.event.Continuation;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.player.PlayerChooseInitialServerEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.proxy.core.ProxyEventBus;
import gg.mylittleplanet.proxy.core.ProxyEventBusType;
import gg.mylittleplanet.proxy.core.annotations.MLPListener;
import gg.mylittleplanet.proxy.logger.DebugSource;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyPlayerNetworkJoinEvent;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyPlayerNetworkPostJoinEvent;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyPlayerNetworkQuitEvent;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyPlayerSwitchServerEvent;
import gg.mylittleplanet.proxy.skyblock.player.MLPProxyPlayer;
import gg.mylittleplanet.proxy.skyblock.player.MLPProxyPlayerManager;
import gg.mylittleplanet.proxy.skyblock.redirect.RedirectedPlayerManager;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerManager;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerType;

import java.util.Optional;
import java.util.UUID;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;
import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPListener
public class PlayerConnectionListener {
    private final RedirectedPlayerManager redirectedPlayerManager = INSTANCE.getRedirectedPlayerManager();
    private final ProxyServerManager proxyServerManager = INSTANCE.getProxyServerManager();
    private final MLPProxyPlayerManager proxyPlayerManager = INSTANCE.getProxyPlayerManager();

    @Subscribe
    public void onPlayerLogin(LoginEvent event, Continuation continuation) {
        INSTANCE.getProxy().getScheduler().buildTask(INSTANCE, () -> {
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
        final ProxyEventBus bus = INSTANCE.getBus(ProxyEventBusType.SKYBLOCK);

        if (previousServer != null) {
            String targetServer = event.getOriginalServer().getServerInfo().getName();
            boolean redirected = false;
            if (this.redirectedPlayerManager.has(playerId)) {
                final ProxyServerType serverType = this.redirectedPlayerManager.get(playerId);
                // Redirect the player to the same server type. If they were in the nether, redirect them to another nether.
                // The redirected player manager can also return a LOBBY fallback in case there's no server available.
                // In case both the previous server type and lobby are unavailable, this will result in a denied response, kicking the player.
                final Optional<RegisteredServer> server = this.proxyServerManager.findBestServer(player, serverType);

                event.setResult(server
                        .map(ServerPreConnectEvent.ServerResult::allowed)
                        .orElseGet(ServerPreConnectEvent.ServerResult::denied)
                );

                targetServer = server
                        .map(registeredServer -> registeredServer.getServerInfo().getName())
                        .orElse(null);

                redirected = true;
                this.redirectedPlayerManager.remove(playerId);
            }

            if (targetServer == null) return;

            final MLPProxyPlayer proxyPlayer = this.proxyPlayerManager.getFromCache(playerId);
            proxyPlayer.setLastServerType(this.proxyServerManager.get(targetServer).serverType());

            final String previousServerName = previousServer.getServerInfo().getName();
            bus.post(new ProxyPlayerSwitchServerEvent(playerId, username, previousServerName, targetServer, redirected));
        }
    }

    @Subscribe
    public void onChooseInitial(PlayerChooseInitialServerEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        final String username = player.getUsername();

        final ProxyEventBus bus = INSTANCE.getBus(ProxyEventBusType.SKYBLOCK);

        bus.post(new ProxyPlayerNetworkJoinEvent(playerId, username));

        final MLPProxyPlayer proxyPlayer = this.proxyPlayerManager.get(player);
        if (proxyPlayer == null) {
            DEBUG_LOGGER.error(
                    DebugSource.PLAYER_DATA,
                    "Unable to find player data for " + username + ". Please report this error!"
            );
            return;
        }

        ProxyServerType lastServerType = proxyPlayer.getLastServerType();
        if (lastServerType == null)
            lastServerType = ProxyServerType.LOBBY;

        final Optional<RegisteredServer> server = this.proxyServerManager.findBestServer(player, lastServerType);
        event.setInitialServer(server.orElse(null));
    }

    @Subscribe
    public void onPostJoin(ServerPostConnectEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        final String username = player.getUsername();

        if (event.getPreviousServer() != null) return;

        final String targetServer = event.getPlayer().getCurrentServer().get().getServerInfo().getName();
        INSTANCE.getBus(ProxyEventBusType.SKYBLOCK).post(new ProxyPlayerNetworkPostJoinEvent(playerId, username, targetServer));
    }

    @Subscribe
    public void onNetworkQuit(DisconnectEvent event) {
        final Player player = event.getPlayer();
        INSTANCE.getBus(ProxyEventBusType.SKYBLOCK).post(new ProxyPlayerNetworkQuitEvent(player.getUniqueId(), player.getUsername()));

        final ProxyServer server = INSTANCE.getProxy();

        if (server.isShuttingDown()) return;

        INSTANCE.getProxy().getScheduler().buildTask(INSTANCE, () ->
                        this.proxyPlayerManager.unloadPlayer(player))
                .schedule();
    }
}
