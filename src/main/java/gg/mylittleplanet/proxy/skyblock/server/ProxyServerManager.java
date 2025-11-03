package gg.mylittleplanet.proxy.skyblock.server;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.commons.data.DataMapManager;
import org.jetbrains.annotations.NotNull;

import java.util.*;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

public class ProxyServerManager extends DataMapManager<String, ProxyServerData> {
    // These factors determine how much they contribute towards a planet's score.
    // FIXME make these configurable
    private static final double PLANET_FACTOR = 1.2;
    private static final double PLAYER_FACTOR = 1.8;

    public @NotNull Optional<@NotNull RegisteredServer> findBestServer(@NotNull Player player) {
        final String possibleServer = INSTANCE.getProxyPlanetManager().getServerByMembers(player.getUniqueId());
        if (possibleServer != null)
            return INSTANCE.getProxy().getServer(possibleServer);

        final List<ProxyServerData> available = new ArrayList<>(this.getValues()
                .stream()
                .filter(ProxyServerData::hostMode)
                .toList());
        if (available.isEmpty())
            return Optional.empty();

        final List<TemporaryServerInfo> serverInfo = available.stream()
                .map(server -> TemporaryServerInfo.create(server.serverId()))
                .sorted(Comparator.comparingDouble(TemporaryServerInfo::score))
                .toList();
        System.out.println(serverInfo);

        return Optional.of(serverInfo.getFirst().server());
    }

    record TemporaryServerInfo(@NotNull RegisteredServer server, double score) {

        public static TemporaryServerInfo create(@NotNull String serverId) {
            final RegisteredServer server = INSTANCE.getProxy().getServer(serverId)
                    .orElseThrow();

            final double playerScore = server
                    .getPlayersConnected()
                    .size() * PLAYER_FACTOR;

            final double planetScore = INSTANCE.getProxyPlanetManager().getOrDefault(serverId, HashSet::new).size() * PLANET_FACTOR;

            return new TemporaryServerInfo(
                    server,
                    playerScore + planetScore
            );
        }
    }
}
