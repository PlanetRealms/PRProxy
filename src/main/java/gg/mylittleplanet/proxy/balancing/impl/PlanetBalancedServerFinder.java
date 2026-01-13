package gg.mylittleplanet.proxy.balancing.impl;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.protocol.server.ProtocolServerData;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import gg.mylittleplanet.proxy.balancing.BalancedServerFinder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

import java.util.*;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

public class PlanetBalancedServerFinder implements BalancedServerFinder {
    private final double planetFactor;
    private final double playerFactor;

    public PlanetBalancedServerFinder() {
        final ConfigurationNode node = INSTANCE.getConfig().node("planet-balance");

        this.planetFactor = node.node("planet-factor").getDouble();
        this.playerFactor = node.node("player-factor").getDouble();
    }

    @Override
    public @Nullable RegisteredServer findServer(@NotNull UUID playerId, @NotNull List<@NotNull ProtocolServerData> servers) {
        final RegisteredServer possibleServer = INSTANCE.getProxyPlanetManager().getServerByPlayerId(playerId, ProtocolServerType.PLANETS);
        if (possibleServer != null)
            return possibleServer;

        final List<TemporaryServerInfo> serverInfos = servers
                .stream()
                .map(serverData -> this.createTemporaryServerInfo(serverData.serverId()))
                .sorted(Comparator.comparingDouble(TemporaryServerInfo::score))
                .toList();

        if (serverInfos.isEmpty())
            return null;

        return serverInfos.getFirst().server();
    }

    private @NotNull TemporaryServerInfo createTemporaryServerInfo(@NotNull String serverId) {
        final RegisteredServer server = INSTANCE.getProxy().getServer(serverId)
                .orElseThrow();

        final double playerScore = server
                .getPlayersConnected()
                .size() * this.playerFactor;

        final double planetScore = INSTANCE.getProxyPlanetManager()
                .getOrDefault(serverId, Set::of)
                .size() * this.planetFactor;

        return new TemporaryServerInfo(
                server,
                playerScore + planetScore
        );
    }

    record TemporaryServerInfo(@NotNull RegisteredServer server, double score) {
    }
}
