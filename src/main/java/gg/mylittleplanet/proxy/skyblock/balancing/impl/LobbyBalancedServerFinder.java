package gg.mylittleplanet.proxy.skyblock.balancing.impl;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.proxy.logger.DebugSource;
import gg.mylittleplanet.proxy.skyblock.balancing.BalancedServerFinder;
import gg.mylittleplanet.proxy.skyblock.player.MLPProxyPlayer;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerData;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerType;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

import java.util.*;
import java.util.stream.Stream;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;
import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;

public class LobbyBalancedServerFinder implements BalancedServerFinder {
    private final @NotNull String serverTypeName;
    @Getter(lazy = true)
    private final ProxyServerType serverType = ProxyServerType.valueOf(serverTypeName);

    private final Queue<JoinEvent> eventQueue = new LinkedList<>();
    private final long timeWindowMillis;
    private final double highActivityThreshold;
    private final int maxPlayers;

    public LobbyBalancedServerFinder(@NotNull String serverType) {
        final ConfigurationNode node = INSTANCE.getConfig().node("join-rate");

        this.serverTypeName = serverType;
        this.timeWindowMillis = node.node("time-window").getLong();
        this.highActivityThreshold = node.node("high-activity-threshold").getDouble();
        this.maxPlayers = node.node("max-players").getInt();
    }

    @Override
    public @Nullable RegisteredServer findServer(@NotNull MLPProxyPlayer player, @NotNull List<@NotNull ProxyServerData> servers) {
        final UUID playerId = player.getPlayerId();

        this.addEvent(playerId);

        final RegisteredServer possibleServer = INSTANCE.getProxyPlanetManager().getServerByPlayerId(playerId, this.getServerType());
        if (possibleServer != null) {
            DEBUG_LOGGER.debug(
                    DebugSource.LOBBY_BALANCING,
                    "Sending player " + playerId + " to server " + possibleServer.getServerInfo().getName() + " (members of planet found in another server)"
            );
            return possibleServer;
        }

        final double rate = this.getJoinRate();

        final Stream<TemporaryServerInfo> stream = servers
                .stream()
                .map(serverData -> TemporaryServerInfo.create(serverData.serverId()));

        final boolean highActivity = rate > this.highActivityThreshold;
        final List<TemporaryServerInfo> serverInfos;
        if (highActivity)
            serverInfos = stream
                    .filter(serverInfo -> serverInfo.players() < this.maxPlayers)
                    .sorted(Collections.reverseOrder(Comparator.comparingInt(TemporaryServerInfo::players)))
                    .toList();
        else
            serverInfos = stream
                    .sorted(Comparator.comparingInt(TemporaryServerInfo::players))
                    .toList();

        if (serverInfos.isEmpty()) {
            DEBUG_LOGGER.error(
                    DebugSource.LOBBY_BALANCING,
                    "No suitable server found for player " + playerId
            );
            return null;
        }

        final RegisteredServer server = serverInfos.getFirst().server();
        DEBUG_LOGGER.debug(
                DebugSource.LOBBY_BALANCING,
                "Sending player " + playerId + " to server " + server.getServerInfo().getName() + " (join rate: " + rate + ", is high activity: " + highActivity + ")"
        );

        return server;
    }

    public void addEvent(@NotNull UUID playerId) {
        this.removeExpiredEvents();
        this.eventQueue.offer(new JoinEvent(playerId, System.currentTimeMillis()));
    }

    private void removeExpiredEvents() {
        final long cutoffTime = System.currentTimeMillis() - timeWindowMillis;
        while (!this.eventQueue.isEmpty() && this.eventQueue.peek().timestamp() < cutoffTime)
            this.eventQueue.poll(); // Remove oldest event if it's outside the window
    }

    public double getJoinRate() {
        this.removeExpiredEvents(); // Ensure only relevant events are considered
        if (this.eventQueue.isEmpty())
            return 0.0; // No events in the window

        return this.eventQueue.size() / (this.timeWindowMillis / 1000.0); // Events per second
    }

    public record JoinEvent(@NotNull UUID playerId, long timestamp) {}

    record TemporaryServerInfo(@NotNull RegisteredServer server, int players) {

        public static TemporaryServerInfo create(@NotNull String serverId) {
            final RegisteredServer server = INSTANCE.getProxy().getServer(serverId)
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
