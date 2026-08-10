package com.planetrealms.proxy.balancing.impl;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.PRConfig.JoinRate;
import com.planetrealms.proxy.balancing.BalancedServerFinder;
import com.planetrealms.proxy.player.PRProxyPlayer;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Stream;

import static com.planetrealms.proxy.PRProxy.INSTANCE;
import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

public class LobbyBalancedServerFinder implements BalancedServerFinder {
    private final @NotNull String serverTypeName;
    @Getter(lazy = true)
    private final ProtocolServerType serverType = ProtocolServerType.valueOf(serverTypeName);

    private final Queue<JoinEvent> eventQueue = new LinkedList<>();

    public LobbyBalancedServerFinder(@NotNull String serverType) {
        this.serverTypeName = serverType;
    }

    @Override
    public @Nullable RegisteredServer findServer(@NotNull PRProxyPlayer player, @NotNull List<@NotNull ProtocolServerData> servers) {
        final UUID playerId = player.getPlayerId();
        this.addEvent(playerId);

        final RegisteredServer possibleServer = INSTANCE.getProxyPlanetManager().getServerByPlayerId(playerId, this.getServerType());
        if (possibleServer != null) {
            DEBUG_LOGGER.debug(
                    DebugSourceImpl.LOBBY_BALANCING,
                    "Sending player " + playerId + " to server " + possibleServer.getServerInfo().getName() + " (members of planet found in another server)"
            );
            return possibleServer;
        }

        final double rate = this.getJoinRate();

        final Stream<TemporaryServerInfo> stream = servers
                .stream()
                .map(serverData -> TemporaryServerInfo.create(serverData.serverId()));

        final boolean highActivity = rate > JoinRate.HIGH_ACTIVITY_THRESHOLD.get();
        final List<TemporaryServerInfo> serverInfos;
        if (highActivity)
            serverInfos = stream
                    .filter(serverInfo -> serverInfo.players() < JoinRate.MAX_PLAYERS.get())
                    .sorted(Collections.reverseOrder(Comparator.comparingInt(TemporaryServerInfo::players)))
                    .toList();
        else
            serverInfos = stream
                    .sorted(Comparator.comparingInt(TemporaryServerInfo::players))
                    .toList();

        if (serverInfos.isEmpty()) {
            DEBUG_LOGGER.error(
                    DebugSourceImpl.LOBBY_BALANCING,
                    "No suitable server found for player " + playerId
            );
            return null;
        }

        final RegisteredServer server = serverInfos.getFirst().server();
        DEBUG_LOGGER.debug(
                DebugSourceImpl.LOBBY_BALANCING,
                "Sending player " + playerId + " to server " + server.getServerInfo().getName() + " (join rate: " + rate + ", is high activity: " + highActivity + ")"
        );

        return server;
    }

    public void addEvent(@NotNull UUID playerId) {
        this.removeExpiredEvents();
        this.eventQueue.offer(new JoinEvent(playerId, System.currentTimeMillis()));
    }

    private void removeExpiredEvents() {
        final long cutoffTime = System.currentTimeMillis() - JoinRate.TIME_WINDOW.get();
        while (!this.eventQueue.isEmpty() && this.eventQueue.peek().timestamp() < cutoffTime)
            this.eventQueue.poll(); // Remove oldest event if it's outside the window
    }

    public double getJoinRate() {
        this.removeExpiredEvents(); // Ensure only relevant events are considered
        if (this.eventQueue.isEmpty())
            return 0.0; // No events in the window

        return this.eventQueue.size() / (JoinRate.TIME_WINDOW.get() / 1000.0); // Events per second
    }

    public record JoinEvent(@NotNull UUID playerId, long timestamp) {}

    record TemporaryServerInfo(@NotNull RegisteredServer server, int players) {

        public static TemporaryServerInfo create(@NotNull String serverId) {
            final RegisteredServer server = INSTANCE.getServer().getServer(serverId)
                    .orElseThrow();

            final int players = server
                    .getPlayersConnected()
                    .size();

            return new TemporaryServerInfo(
                    server,
                    players
            );
        }
    }
}
