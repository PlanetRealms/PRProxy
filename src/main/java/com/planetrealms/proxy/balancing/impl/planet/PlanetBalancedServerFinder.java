package com.planetrealms.proxy.balancing.impl.planet;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.proxy.PRConfig.PlanetBalance;
import com.planetrealms.proxy.balancing.BalancedServerFinder;
import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class PlanetBalancedServerFinder implements BalancedServerFinder {

    @Override
    public @Nullable RegisteredServer findServer(
            @NotNull PRProxyPlayer player,
            @NotNull List<@NotNull ProtocolServerData> servers
    ) {
        UUID planetId = player.getPlanetId();
        if (planetId != null) {
            String serverId = INSTANCE.getProxyPlanetManager().getServerByPlanetId(planetId);
            if (serverId != null) {
                Optional<RegisteredServer> affinityServer = INSTANCE.getServer().getServer(serverId);
                if (affinityServer.isPresent()) {
                    DEBUG_LOGGER.info(DebugSourceImpl.PLANET_BALANCING,
                            "Using planet affinity for player " + player.getPlayerId()
                                    + ": planet=" + planetId + ", server=" + serverId);
                    return affinityServer.get();
                }
                DEBUG_LOGGER.info(DebugSourceImpl.PLANET_BALANCING,
                        "Planet affinity points to unregistered server " + serverId);
            }
        }

        TemporaryServerInfo selected = servers.stream()
                .map(data -> create(data.serverId()))
                .flatMap(Optional::stream)
                .min(Comparator.comparingDouble(TemporaryServerInfo::score))
                .orElse(null);

        if (selected == null) {
            DEBUG_LOGGER.info(DebugSourceImpl.PLANET_BALANCING,
                    "No usable planet server found for player " + player.getPlayerId());
            return null;
        }

        DEBUG_LOGGER.info(DebugSourceImpl.PLANET_BALANCING,
                "Selected planet server " + selected.server().getServerInfo().getName()
                        + " for player " + player.getPlayerId()
                        + ", score=" + selected.score());
        return selected.server();
    }

    private Optional<TemporaryServerInfo> create(@NotNull String serverId) {
        Optional<RegisteredServer> registered = INSTANCE.getServer().getServer(serverId);
        if (registered.isEmpty()) return Optional.empty();

        RegisteredServer server = registered.get();
        int players = server.getPlayersConnected().size();
        int planets = INSTANCE.getProxyPlanetManager()
                .getOrDefault(serverId, Set::of)
                .size();

        double score = players * PlanetBalance.PLAYER_FACTOR.get()
                + planets * PlanetBalance.PLANET_FACTOR.get();
        return Optional.of(new TemporaryServerInfo(server, score));
    }

    private record TemporaryServerInfo(
            @NotNull RegisteredServer server,
            double score
    ) {}
}