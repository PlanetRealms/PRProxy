package com.planetrealms.proxy.server.downstream.balancing.impl.planet;

import com.planetrealms.proxy.planet.ProxyPlanetManager;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.proxy.PRConfig.PlanetBalance;
import com.planetrealms.proxy.server.downstream.balancing.BalancedServerFinder;
import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * A {@link BalancedServerFinder} implementation that balances players across servers based on their planet affinity.
 * <p>
 * This implementation first checks if the player has a planet affinity and attempts to find a server that already hosts that planet.
 * If such a server is found, it is returned as the preferred server for the player.
 * If no such server is found, it falls back to selecting a server based on a scoring system that considers the number of players
 * and the number of planets associated with each server.
 */
public class PlanetBalancedServerFinder implements BalancedServerFinder<GameServer> {

    @Override
    public @Nullable GameServer findServer(
            @NotNull PRProxyPlayer player,
            @NotNull Collection<@NotNull GameServer> servers
    ) {
        final ProxyPlanetManager planetManager = INSTANCE.getProxyPlanetManager();
        final GameServerManager gameServerManager = INSTANCE.getGameServerManager();

        final UUID planetId = player.getPlanetId();
        if (planetId != null) {
            final String serverId = planetManager.getServerByPlanetId(planetId);
            if (serverId != null) {
                final GameServer affinityServer = gameServerManager.get(serverId);
                if (affinityServer != null) {
                    DEBUG_LOGGER.debug(
                            DebugSourceImpl.BALANCED_SERVER_FINDER,
                            "Using planet affinity for player " + player.getPlayerId()
                                    + ": planet=" + planetId + ", server=" + serverId
                    );
                    return affinityServer;
                }
                DEBUG_LOGGER.debug(
                        DebugSourceImpl.BALANCED_SERVER_FINDER,
                        "Planet affinity points to unregistered server " + serverId
                );
            }
        }

        final TemporaryServerInfo selected = servers.stream()
                .map(this::create)
                .filter(Objects::nonNull)
                .min(Comparator.comparingDouble(TemporaryServerInfo::score))
                .orElse(null);

        if (selected == null) {
            DEBUG_LOGGER.warn(
                    DebugSourceImpl.BALANCED_SERVER_FINDER,
                    "No usable planet server found for player " + player.getPlayerId()
            );
            return null;
        }

        DEBUG_LOGGER.debug(
                DebugSourceImpl.BALANCED_SERVER_FINDER,
                "Selected planet server " + selected.server().getServerId()
                        + " for player " + player.getPlayerId()
                        + ", score=" + selected.score()
        );

        return selected.server();
    }

    private @Nullable TemporaryServerInfo create(@NotNull GameServer gameServer) {
        final Optional<RegisteredServer> registered = gameServer.getRegisteredServer();
        if (registered.isEmpty())
            return null;

        final RegisteredServer server = registered.get();
        final int players = server.getPlayersConnected().size();
        final int planets = INSTANCE.getProxyPlanetManager()
                .getOrDefault(gameServer.getServerId(), Set::of)
                .size();

        // score based on number of players and number of planets, lower is better
        final double score = players * PlanetBalance.PLAYER_FACTOR.get()
                + planets * PlanetBalance.PLANET_FACTOR.get();

        return new TemporaryServerInfo(gameServer, score);
    }

    private record TemporaryServerInfo(
            @NotNull GameServer server,
            double score
    ) {
    }
}