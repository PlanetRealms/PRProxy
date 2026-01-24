package gg.mylittleplanet.proxy.player.listener;

import com.velocitypowered.api.event.Continuation;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.event.player.PlayerChooseInitialServerEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.scheduler.Scheduler;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import gg.mylittleplanet.proxy.core.annotations.MLPListener;
import gg.mylittleplanet.proxy.player.MLPProxyPlayer;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import gg.mylittleplanet.proxy.server.BackendServerManager;

import java.util.Optional;
import java.util.UUID;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;
import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPListener
public class PlayerConnectionListener {
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();
    private final MLPProxyPlayerManager proxyPlayerManager = INSTANCE.getProxyPlayerManager();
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
