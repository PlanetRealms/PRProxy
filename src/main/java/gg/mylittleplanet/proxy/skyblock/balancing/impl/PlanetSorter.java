package gg.mylittleplanet.proxy.skyblock.balancing.impl;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.proxy.skyblock.balancing.ServerSorter;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerData;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

public class PlanetSorter implements ServerSorter {
    private static final double PLANET_FACTOR = 1.2;
    private static final double PLAYER_FACTOR = 1.8;

    @Override
    public @Nullable RegisteredServer findServer(@NotNull UUID playerId, @NotNull List<@NotNull ProxyServerData> servers) {
        final RegisteredServer possibleServer = INSTANCE.getProxyPlanetManager().getServerByMembers(playerId, ProxyServerType.PLANETS);
        if (possibleServer != null)
            return possibleServer;

        final List<TemporaryServerInfo> serverInfos = servers
                .stream()
                .map(serverData -> TemporaryServerInfo.create(serverData.serverId()))
                .sorted(Comparator.comparingDouble(TemporaryServerInfo::score))
                .toList();

        if (serverInfos.isEmpty())
            return null;

        return serverInfos.getFirst().server();
    }

    record TemporaryServerInfo(@NotNull RegisteredServer server, double score) {

        public static TemporaryServerInfo create(@NotNull String serverId) {
            final RegisteredServer server = INSTANCE.getProxy().getServer(serverId)
                    .orElseThrow();

            final double playerScore = server
                    .getPlayersConnected()
                    .size() * PLAYER_FACTOR;

            final double planetScore = INSTANCE.getProxyPlanetManager()
                    .getOrDefault(serverId, Set::of)
                    .size() * PLANET_FACTOR;

            return new TemporaryServerInfo(
                    server,
                    playerScore + planetScore
            );
        }
    }
}
