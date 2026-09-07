package com.planetrealms.proxy.balancing.impl.social;

import com.planetrealms.proxy.balancing.affinity.SocialAffinityProvider;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.proxy.PRConfig.SocialBalance;
import com.planetrealms.proxy.balancing.BalancedServerFinder;
import com.planetrealms.proxy.player.PRProxyPlayer;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * Selects a server using both load and social affinity.
 * <p>
 * This class does not queue players. Queueing is network admission control
 * and belongs in ConnectionRouter/PlayerConnectionListener.
 */
@RequiredArgsConstructor
public class SocialBalancedServerFinder implements BalancedServerFinder {
    private final ProxyServer proxyServer = INSTANCE.getServer();
    private final @NotNull SocialServerStateManager states = new SocialServerStateManager();
    private final @NotNull SocialAffinityProvider affinityProvider;

    @Override
    public @Nullable RegisteredServer findServer(
            @NotNull PRProxyPlayer player,
            @NotNull List<@NotNull ProtocolServerData> servers
    ) {
        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Finding social server for player " + player.getPlayerId()
        );
        List<ServerScore> candidates = servers.stream()
                .map(ProtocolServerData::serverId)
                .map(serverId -> this.createScore(player, serverId))
                .flatMap(Optional::stream)
                .filter(candidate -> states.get(candidate.serverId()) != SocialServerActivityState.RESERVE)
                .toList();

        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Found " + candidates.size() + " active candidate social servers for player " + player.getPlayerId()
        );

        if (candidates.isEmpty()) {
            final Optional<ServerScore> reserve = servers.stream()
                    .map(ProtocolServerData::serverId)
                    .map(serverId -> this.createScore(player, serverId))
                    .flatMap(Optional::stream)
                    .filter(candidate -> states.get(candidate.serverId()) == SocialServerActivityState.RESERVE)
                    .min(Comparator.comparingInt(ServerScore::players));

            if (reserve.isEmpty()) {
                DEBUG_LOGGER.info(
                        DebugSourceImpl.SOCIAL_BALANCING,
                        "No active or reserve social servers available for player " + player.getPlayerId()
                );
                return null;
            }

            final ServerScore promoted = reserve.get();
            states.set(promoted.serverId(), SocialServerActivityState.SEEDING);
            candidates = List.of(promoted);

            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "Started seeding social server " + promoted.serverId() + " from reserve for player "
                            + player.getPlayerId()
            );
        }

        // select server with best score (highest social affinity, lowest load)
        final ServerScore selected = candidates.stream()
                .max(Comparator.comparingDouble(ServerScore::score))
                .orElse(null);

        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Selected social server " + selected.serverId()
                        + " for player " + player.getPlayerId()
                        + ", score=" + selected.score()
                        + ", players=" + selected.players()
                        + ", friends=" + selected.friends()
                        + ", planetMembers=" + selected.planetMembers()
        );

        return proxyServer.getServer(selected.serverId()).orElse(null);
    }

    @Override
    public @Nullable RegisteredServer findInitialServer(
            @NotNull PRProxyPlayer player,
            @NotNull List<@NotNull ProtocolServerData> servers
    ) {
        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Finding initial social server for player " + player.getPlayerId()
        );

        final List<ProtocolServerData> availableServers = servers.stream()
                .peek(data -> DEBUG_LOGGER.info(
                        DebugSourceImpl.SOCIAL_BALANCING,
                        "Social server " + data.serverId() + " is above soft-cap: " + !this.isBelowSoftCap(data.serverId())
                ))
                .filter(data -> this.isBelowSoftCap(data.serverId()))
                .toList();

        if (availableServers.isEmpty()) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "All " + servers.size() + " social servers are at or above soft-cap for player "
                            + player.getPlayerId()
            );
            return null;
        }

        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Found available social servers for player " + player.getPlayerId() + ": " + availableServers.size()
        );
        return this.findServer(player, availableServers);
    }


    private boolean isBelowSoftCap(@NotNull String serverId) {
        return proxyServer.getServer(serverId)
                .map(server -> server.getPlayersConnected().size() < SocialBalance.SOFT_CAP.get())
                .orElse(false);
    }

    private Optional<ServerScore> createScore(
            @NotNull PRProxyPlayer player,
            @NotNull String serverId
    ) {
        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Creating score for player " + player.getPlayerId() + " on server " + serverId
        );
        final Optional<RegisteredServer> registered = proxyServer.getServer(serverId);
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

        return Optional.of(new ServerScore(
                serverId,
                players,
                friends,
                planetMembers,
                score
        ));
    }

    private record ServerScore(
            @NotNull String serverId,
            int players,
            int friends,
            int planetMembers,
            double score
    ) {
    }
}