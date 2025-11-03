package gg.mylittleplanet.proxy.skyblock.backend_bound.listener;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.proxy.core.ProxyEventBusType;
import gg.mylittleplanet.proxy.core.annotations.MLPListener;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyPlayerNetworkJoinEvent;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyPlayerNetworkQuitEvent;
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
        if (event.getPreviousServer() != null) {
            if (this.redirectedPlayerManager.has(playerId)) {
                event.setResult(this.getResult(player));
                this.redirectedPlayerManager.remove(playerId);
            }

            return;
        }

        INSTANCE.getBus(ProxyEventBusType.SKYBLOCK).post(new ProxyPlayerNetworkJoinEvent(playerId, player.getUsername()));
        event.setResult(this.getResult(player));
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
