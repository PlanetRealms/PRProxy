package gg.mylittleplanet.proxy.skyblock.backend_bound.listener;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.proxy.core.ProxyEventBus;
import gg.mylittleplanet.proxy.core.ProxyEventBusType;
import gg.mylittleplanet.proxy.core.annotations.MLPListener;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyPlayerNetworkJoinEvent;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyPlayerNetworkPostJoinEvent;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyPlayerNetworkQuitEvent;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyPlayerSwitchServerEvent;
import gg.mylittleplanet.proxy.skyblock.redirect.RedirectedPlayerManager;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPListener
public class PlayerConnectionListener {
    private final RedirectedPlayerManager redirectedPlayerManager = INSTANCE.getRedirectedPlayerManager();

    @Subscribe
    public void onNetworkJoin(ServerPreConnectEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        final String username = player.getUsername();

        final ProxyEventBus bus = INSTANCE.getBus(ProxyEventBusType.SKYBLOCK);
        final RegisteredServer previousServer = event.getPreviousServer();

        if (previousServer != null) {
            String targetServer = event.getOriginalServer().getServerInfo().getName();
            boolean redirected = false;
            if (this.redirectedPlayerManager.has(playerId)) {
                event.setResult(this.getResult(player));
                targetServer = event.getResult().getServer()
                        .map(registeredServer -> registeredServer.getServerInfo().getName())
                        .orElse(null);
                redirected = true;

                this.redirectedPlayerManager.remove(playerId);
            }

            if (targetServer == null) return;

            final String previousServerName = previousServer.getServerInfo().getName();
            bus.post(new ProxyPlayerSwitchServerEvent(playerId, username, previousServerName, targetServer, redirected));

            return;
        }

        bus.post(new ProxyPlayerNetworkJoinEvent(playerId, username));
        event.setResult(this.getResult(player));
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
    }

    private @NotNull ServerPreConnectEvent.ServerResult getResult(@NotNull Player player) {
        final @NotNull Optional<@NotNull RegisteredServer> server = INSTANCE.getProxyServerManager().findBestServer(player);
        server.ifPresent(registeredServer -> System.out.println("Redirected " + player.getUsername() + " to " + registeredServer));

        return server
                .map(ServerPreConnectEvent.ServerResult::allowed)
                .orElseGet(ServerPreConnectEvent.ServerResult::denied);
    }
}
