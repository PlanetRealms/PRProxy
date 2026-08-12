package com.planetrealms.proxy.balancing.impl.social;

import com.planetrealms.proxy.balancing.affinity.DefaultSocialAffinityProvider;
import com.planetrealms.proxy.balancing.affinity.SocialAffinityProvider;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.PRConfig.SocialBalance;
import com.planetrealms.proxy.balancing.BalancedServerFinder;
import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * Selects a server using both load and social affinity.
 *
 * This class does not queue players. Queueing is network admission control
 * and belongs in ConnectionRouter/PlayerConnectionListener.
 */
public class SocialBalancedServerFinder implements BalancedServerFinder {

    private final @NotNull ProtocolServerType type;
    private final @NotNull SocialAffinityProvider affinityProvider;
    private final @NotNull SocialServerStateManager states = new SocialServerStateManager();

    public SocialBalancedServerFinder(@NotNull ProtocolServerType type) {
        this(type, new DefaultSocialAffinityProvider());
    }

    public SocialBalancedServerFinder(
            @NotNull ProtocolServerType type,
            @NotNull SocialAffinityProvider affinityProvider
    ) {
        this.type = type;
        this.affinityProvider = affinityProvider;
    }

    public void register(@NotNull String serverId) {
        states.register(serverId);
    }

    public void remove(@NotNull String serverId) {
        states.remove(serverId);
    }

    @Override
    public @Nullable RegisteredServer findServer(
            @NotNull PRProxyPlayer player,
            @NotNull List<@NotNull ProtocolServerData> servers
    ) {
        List<ServerScore> candidates = servers.stream()
                .map(ProtocolServerData::serverId)
                .map(serverId -> createScore(player, serverId))
                .flatMap(Optional::stream)
                .filter(candidate ->
                        states.get(candidate.serverId())
                                != SocialServerState.RESERVE)
                .toList();

        if (candidates.isEmpty()) {
            Optional<ServerScore> reserve = servers.stream()
                    .map(ProtocolServerData::serverId)
                    .map(serverId -> createScore(player, serverId))
                    .flatMap(Optional::stream)
                    .filter(candidate ->
                            states.get(candidate.serverId())
                                    == SocialServerState.RESERVE)
                    .min(Comparator.comparingInt(ServerScore::players));

            if (reserve.isEmpty()) {
                DEBUG_LOGGER.info(
                        DebugSourceImpl.SOCIAL_BALANCING,
                        "No social server available for "
                                + player.getPlayerId()
                );
                return null;
            }

            ServerScore promoted = reserve.get();
            states.set(promoted.serverId(), SocialServerState.SEEDING);
            candidates = List.of(promoted);
        }

        ServerScore selected = candidates.stream()
                .max(Comparator.comparingDouble(ServerScore::score))
                .orElse(null);

        if (selected == null) {
            return null;
        }

        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Selected social server " + selected.serverId()
                        + " for player " + player.getPlayerId()
                        + ", score=" + selected.score()
                        + ", players=" + selected.players()
                        + ", friends=" + selected.friends()
                        + ", planetMembers=" + selected.planetMembers()
        );

        return resolve(selected.serverId()).orElse(null);
    }

    @Override
    public @Nullable RegisteredServer findInitialServer(
            @NotNull PRProxyPlayer player,
            @NotNull List<@NotNull ProtocolServerData> servers
    ) {
        List<ProtocolServerData> availableServers = servers.stream()
                .filter(data -> isBelowSoftCap(data.serverId()))
                .toList();

        if (availableServers.isEmpty()) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "All social servers are at or above soft-cap for player "
                            + player.getPlayerId()
            );
            return null;
        }

        return findServer(player, availableServers);
    }

    private boolean isBelowSoftCap(@NotNull String serverId) {
        return INSTANCE.getServer()
                .getServer(serverId)
                .map(server -> server.getPlayersConnected().size()
                        < SocialBalance.SOFT_CAP.get())
                .orElse(false);
    }

    private Optional<ServerScore> createScore(
            @NotNull PRProxyPlayer player,
            @NotNull String serverId
    ) {
        Optional<RegisteredServer> registered = resolve(serverId);
        if (registered.isEmpty()) {
            return Optional.empty();
        }

        RegisteredServer server = registered.get();

        int players = server.getPlayersConnected().size();
        int friends = Math.max(
                0,
                affinityProvider.friendsOnServer(player, server)
        );
        int planetMembers = Math.max(
                0,
                affinityProvider.planetMembersOnServer(player, server)
        );

        double loadRatio = (double) players
                / Math.max(1, SocialBalance.SOFT_CAP.get());

        double socialScore =
                Math.log1p(friends)
                        * SocialBalance.FRIEND_WEIGHT.get()
                        + Math.log1p(planetMembers)
                        * SocialBalance.PLANET_MEMBER_WEIGHT.get();

        double loadPenalty =
                loadRatio * SocialBalance.LOAD_WEIGHT.get();

        double score = socialScore - loadPenalty;

        return Optional.of(new ServerScore(
                serverId,
                players,
                friends,
                planetMembers,
                score
        ));
    }

    private Optional<RegisteredServer> resolve(@NotNull String serverId) {
        return INSTANCE.getServer().getServer(serverId);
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