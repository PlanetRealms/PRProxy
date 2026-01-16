package gg.mylittleplanet.proxy.skyblock.balancing.impl;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.proxy.logger.DebugSource;
import gg.mylittleplanet.proxy.skyblock.balancing.BalancedServerFinder;
import gg.mylittleplanet.proxy.skyblock.player.MLPProxyPlayer;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

import java.util.*;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;
import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;

public class PlanetBalancedServerFinder implements BalancedServerFinder {
    private final double planetFactor;
    private final double playerFactor;

    public PlanetBalancedServerFinder() {
        final ConfigurationNode node = INSTANCE.getConfig().node("planet-balance");

        this.planetFactor = node.node("planet-factor").getDouble();
        this.playerFactor = node.node("player-factor").getDouble();
    }

    @Override
    public @Nullable RegisteredServer findServer(@NotNull MLPProxyPlayer player, @NotNull List<@NotNull ProxyServerData> servers) {
        final UUID playerId = player.getPlayerId();
        final UUID planetId = player.getPlanetId();

        if (planetId != null) {
            final String possibleServerName = INSTANCE.getProxyPlanetManager().getServerByPlanetId(planetId);
            if (possibleServerName != null) {
                final RegisteredServer possibleServer = INSTANCE.getProxy().getServer(possibleServerName).orElseThrow();

                DEBUG_LOGGER.debug(
                        DebugSource.PLANET_BALANCING,
                        "Sending player " + playerId + " to server " + possibleServerName + " (planet already loaded)"
                );

                return possibleServer;
            }
        }

        final List<TemporaryServerInfo> serverInfos = servers
                .stream()
                .map(serverData -> this.createTemporaryServerInfo(serverData.serverId()))
                .sorted(Comparator.comparingDouble(TemporaryServerInfo::score))
                .toList();

        if (serverInfos.isEmpty()) {
            DEBUG_LOGGER.error(
                    DebugSource.PLANET_BALANCING,
                    "No suitable server found for player " + playerId
            );
            return null;
        }

        RegisteredServer server = serverInfos.getFirst().server();
        DEBUG_LOGGER.debug(
                DebugSource.PLANET_BALANCING,
                "Sending player " + playerId + " to server " + server.getServerInfo().getName()
        );
        return server;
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
