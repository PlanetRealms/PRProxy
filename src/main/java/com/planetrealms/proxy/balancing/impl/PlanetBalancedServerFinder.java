package com.planetrealms.proxy.balancing.impl;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.proxy.PRConfig.PlanetBalance;
import com.planetrealms.proxy.balancing.BalancedServerFinder;
import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static com.planetrealms.proxy.PRProxy.INSTANCE;
import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

public class PlanetBalancedServerFinder implements BalancedServerFinder {

    @Override
    public @Nullable RegisteredServer findServer(@NotNull PRProxyPlayer player, @NotNull List<@NotNull ProtocolServerData> servers) {
        final UUID playerId = player.getPlayerId();
        final UUID planetId = player.getPlanetId();

        if (planetId != null) {
            final String possibleServerName = INSTANCE.getProxyPlanetManager().getServerByPlanetId(planetId);
            if (possibleServerName != null) {
                final RegisteredServer possibleServer = INSTANCE.getServer().getServer(possibleServerName).orElseThrow();

                DEBUG_LOGGER.debug(
                        DebugSourceImpl.PLANET_BALANCING,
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
                    DebugSourceImpl.PLANET_BALANCING,
                    "No suitable server found for player " + playerId
            );
            return null;
        }

        final RegisteredServer server = serverInfos.getFirst().server();
        DEBUG_LOGGER.debug(
                DebugSourceImpl.PLANET_BALANCING,
                "Sending player " + playerId + " to server " + server.getServerInfo().getName()
        );
        return server;
    }

    private @NotNull TemporaryServerInfo createTemporaryServerInfo(@NotNull String serverId) {
        final RegisteredServer server = INSTANCE.getServer().getServer(serverId)
                .orElseThrow();

        final double playerScore = server
                .getPlayersConnected()
                .size() * PlanetBalance.PLAYER_FACTOR.get();

        final double planetScore = INSTANCE.getProxyPlanetManager()
                .getOrDefault(serverId, Set::of)
                .size() * PlanetBalance.PLANET_FACTOR.get();

        return new TemporaryServerInfo(
                server,
                playerScore + planetScore
        );
    }

    record TemporaryServerInfo(@NotNull RegisteredServer server, double score) {
    }
}
