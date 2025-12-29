package gg.mylittleplanet.proxy.skyblock.balancing.impl;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.proxy.skyblock.balancing.ServerSorter;
import gg.mylittleplanet.proxy.skyblock.planet.ProxyPlanetData;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

import java.util.*;
import java.util.stream.Stream;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

public class LobbySorter implements ServerSorter {
    private final String serverType;

    private final Queue<JoinEvent> eventQueue = new LinkedList<>();
    private final long timeWindowMillis;
    private final double highActivityThreshold;
    private final int maxPlayers;

    public LobbySorter(@NotNull String serverType) {
        this.serverType = serverType; // workaround cuz u can't reference the enum

        final ConfigurationNode node = INSTANCE.getConfig().node("join-rate");

        this.timeWindowMillis = node.node("time-window").getLong();
        this.highActivityThreshold = node.node("high-activity-threshold").getDouble();
        this.maxPlayers = node.node("max-players").getInt();
    }

    @Override
    public @Nullable RegisteredServer findServer(@NotNull UUID playerId, @NotNull List<@NotNull ProxyServerData> servers) {
        this.addEvent(playerId);

        final ProxyPlanetData planetData = INSTANCE.getProxyPlanetManager()
                .getPlanetDataByMembers(playerId);
        // first, let's check the planet data, and see if there's online members in the same server type
        if (planetData != null) {
            RegisteredServer server = null;
            for (UUID partner : planetData.planetMembers()) {
                if (partner.equals(playerId)) continue;

                final Player partnerPlayer = INSTANCE.getProxy().getPlayer(partner)
                        .orElse(null);
                if (partnerPlayer == null) continue;

                final RegisteredServer possibleServer = partnerPlayer
                        .getCurrentServer()
                        .orElseThrow()
                        .getServer();

                if (INSTANCE.getProxyServerManager().get(possibleServer.getServerInfo().getName()).serverType().name().equals(this.serverType)) {
                    // found a server that matches server type, no need to check further
                    server = possibleServer;
                    break;
                }
            }

            if (server != null)
                return server;
        }

        final double rate = this.getJoinRate();

        final Stream<TemporaryServerInfo> stream = servers
                .stream()
                .map(serverData -> TemporaryServerInfo.create(serverData.serverId()));

        final List<TemporaryServerInfo> serverInfos;
        if (rate < this.highActivityThreshold)
            serverInfos = stream
                    .filter(serverInfo -> serverInfo.players() < this.maxPlayers)
                    .sorted(Collections.reverseOrder(Comparator.comparingInt(TemporaryServerInfo::players)))
                    .toList();
        else
            serverInfos = stream
                    .sorted(Comparator.comparingInt(TemporaryServerInfo::players))
                    .toList();

        if (serverInfos.isEmpty())
            return null;

        return serverInfos.getFirst().server();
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
