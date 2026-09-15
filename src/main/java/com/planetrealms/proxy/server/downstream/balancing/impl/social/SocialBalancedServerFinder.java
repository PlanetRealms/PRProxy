package com.planetrealms.proxy.server.downstream.balancing.impl.social;

import com.planetrealms.proxy.server.downstream.GameServerIndexes;
import com.planetrealms.proxy.server.downstream.balancing.affinity.SocialAffinityProvider;
import com.planetrealms.proxy.server.downstream.SocialGameServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.proxy.PRConfig.SocialBalance;
import com.planetrealms.proxy.server.downstream.balancing.BalancedServerFinder;
import com.planetrealms.proxy.player.PRProxyPlayer;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * Selects a server using both load and social affinity.
 * <p>
 * This class does not queue players. Queueing is network admission control
 * and belongs in PlayerConnectionRouter/PlayerConnectionListener.
 */
@RequiredArgsConstructor
public class SocialBalancedServerFinder implements BalancedServerFinder<SocialGameServer> {
    private final @NotNull SocialAffinityProvider affinityProvider;

    @Override
    public @Nullable SocialGameServer findServer(
            @NotNull PRProxyPlayer player,
            @NotNull Collection<@NotNull SocialGameServer> servers
    ) {
        DEBUG_LOGGER.debug(
                DebugSourceImpl.BALANCED_SERVER_FINDER,
                "Finding social server for player " + player.getPlayerId()
        );
        List<ServerScore> candidates = servers.stream()
                .filter(server -> server.getActivityState() != SocialServerState.RESERVE)
                .map(server -> this.createScore(player, server))
                .flatMap(Optional::stream)
                .toList();

        DEBUG_LOGGER.debug(
                DebugSourceImpl.BALANCED_SERVER_FINDER,
                "Found " + candidates.size() + " active candidate social servers for player " + player.getPlayerId()
        );

        if (candidates.isEmpty()) {
            final Optional<ServerScore> reserve = servers.stream()
                    .filter(server -> server.getActivityState() == SocialServerState.RESERVE)
                    .map(server -> this.createScore(player, server))
                    .flatMap(Optional::stream)
                    .min(Comparator.comparingInt(ServerScore::players));

            if (reserve.isEmpty()) {
                DEBUG_LOGGER.warn(
                        DebugSourceImpl.BALANCED_SERVER_FINDER,
                        "No active or reserve social servers available for player " + player.getPlayerId()
                );
                return null;
            }

            final ServerScore promoted = reserve.get();
            INSTANCE.getGameServerManager().updateByValue(promoted.socialServer, GameServerIndexes.SOCIAL_SERVER_ACTIVITY_STATE_INDEX, SocialServerState.SEEDING);
            candidates = List.of(promoted);

            DEBUG_LOGGER.info(
                    DebugSourceImpl.BALANCED_SERVER_FINDER,
                    "Started seeding social server " + promoted.socialServer.getServerId() + " from reserve for player "
                            + player.getPlayerId()
            );
        }

        // select server with best score (highest social affinity, lowest load)
        final ServerScore selected = candidates.stream()
                .max(Comparator.comparingDouble(ServerScore::score))
                .orElse(null);

        DEBUG_LOGGER.debug(
                DebugSourceImpl.BALANCED_SERVER_FINDER,
                "Selected social server " + selected.socialServer.getServerId()
                        + " for player " + player.getPlayerId()
                        + ", score=" + selected.score()
                        + ", players=" + selected.players()
                        + ", friends=" + selected.friends()
                        + ", planetMembers=" + selected.planetMembers()
        );

        return selected.socialServer;
    }

    @Override
    public @Nullable SocialGameServer findInitialServer(
            @NotNull PRProxyPlayer player,
            @NotNull Collection<@NotNull SocialGameServer> servers
    ) {
        DEBUG_LOGGER.debug(
                DebugSourceImpl.BALANCED_SERVER_FINDER,
                "Finding initial social server for player " + player.getPlayerId()
        );

        final List<SocialGameServer> availableServers = new ArrayList<>();
        for (SocialGameServer server : servers) {
            if (this.isBelowSoftCap(server)) {
                availableServers.add(server);
            } else {
                INSTANCE.getGameServerManager().updateByValue(server, GameServerIndexes.SOCIAL_SERVER_ACTIVITY_STATE_INDEX, SocialServerState.SOFT_CAP);
            }
        }

        if (availableServers.isEmpty()) {
            DEBUG_LOGGER.warn(
                    DebugSourceImpl.BALANCED_SERVER_FINDER,
                    "All " + servers.size() + " social servers are at or above soft-cap for player "
                            + player.getPlayerId()
            );
            return null;
        }

        DEBUG_LOGGER.debug(
                DebugSourceImpl.BALANCED_SERVER_FINDER,
                "Found available social servers for player " + player.getPlayerId() + ": " + availableServers.size()
        );
        return this.findServer(player, availableServers);
    }

    private boolean isBelowSoftCap(@NotNull SocialGameServer socialServer) {
        return socialServer.getRegisteredServer()
                .map(server -> server.getPlayersConnected().size() < SocialBalance.SOFT_CAP.get())
                .orElse(false);
    }

    private Optional<ServerScore> createScore(
            @NotNull PRProxyPlayer player,
            @NotNull SocialGameServer socialServer
    ) {
        DEBUG_LOGGER.debug(
                DebugSourceImpl.BALANCED_SERVER_FINDER,
                "Creating score for player " + player.getPlayerId() + " on server " + socialServer.getServerId()
        );
        final Optional<RegisteredServer> registered = socialServer.getRegisteredServer();
        if (registered.isEmpty())
            return Optional.empty();

        final RegisteredServer server = registered.get();

        final int players = server.getPlayersConnected().size();
        final int friends = Math.max(
                0,
                affinityProvider.friendsOnServer(player, server)
        );
        final int planetMembers = Math.max(
                0,
                affinityProvider.planetMembersOnServer(player, server)
        );

        final double loadRatio = (double) players / Math.max(1, SocialBalance.SOFT_CAP.get());

        final double socialScore =
                Math.log1p(friends)
                        * SocialBalance.FRIEND_WEIGHT.get()
                        + Math.log1p(planetMembers)
                        * SocialBalance.PLANET_MEMBER_WEIGHT.get();

        final double loadPenalty =
                loadRatio * SocialBalance.LOAD_WEIGHT.get();

        final double score = socialScore - loadPenalty;

        final var serverScore = new ServerScore(
                socialServer,
                players,
                friends,
                planetMembers,
                score
        );
        DEBUG_LOGGER.debug(
                DebugSourceImpl.BALANCED_SERVER_FINDER,
                "Score for player " + player.getPlayerId() + " on server " + socialScore
        );
        return Optional.of(serverScore);
    }

    private record ServerScore(
            @NotNull SocialGameServer socialServer,
            int players,
            int friends,
            int planetMembers,
            double score
    ) {
    }
}