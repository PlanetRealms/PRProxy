// package: com.planetrealms.proxy.test.listeners
package com.planetrealms.proxy.test.listeners;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.BackendServerManager;
import com.planetrealms.proxy.server.BackendServerType;
import com.planetrealms.testevents.proxy.ProxyServer;
import com.planetrealms.testevents.proxy.impl.SendPlayerToServerEvent;
import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

public final class SendPlayerToServerTestListener implements RPCEventSubscriber<SendPlayerToServerEvent> {
    private final BackendServerManager backendServerManager = PRProxy.INSTANCE.getBackendServerManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull SendPlayerToServerEvent event) {
        Player player = PRProxy.INSTANCE.getServer().getPlayer(event.getPlayerName()).orElse(null);
        PRProxyPlayer proxyPlayer = PRProxy.INSTANCE.getProxyPlayerManager().getFromCache(player);
        AtomicReference<ProxyServer> result = new AtomicReference<>(null);

        if (proxyPlayer != null) {
            backendServerManager.findBestServer(proxyPlayer, BackendServerType.getServerType(event.getTargetServerType()))
                    .ifPresent(chosen -> {
                        // Attempt to connect player to chosen backend via Velocity API:
                        player.createConnectionRequest(chosen).connect().thenAccept(connection -> {
                            // Build the ProxyServer response similar to GetPlayerServerTestListener
                            Set<String> playersOnServer = chosen.getPlayersConnected().stream()
                                    .map(Player::getUsername)
                                    .collect(Collectors.toUnmodifiableSet());

                            ProtocolServerData protocolServerData = new ProtocolServerData(
                                    chosen.getServerInfo().getName(),
                                    event.getTargetServerType()
                            );
                            result.set(new ProxyServer(protocolServerData, playersOnServer));
                            // Connection successful, you can handle post-connection logic here if needed.
                        }).exceptionally(ex -> {
                            // Handle connection failure (e.g., log the error)
                            ex.printStackTrace();
                            return null;
                        });
                    });
        }

        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, result.get()));
    }
}
