package com.planetrealms.proxy.player.connection;

import com.planetrealms.proxy.server.downstream.*;
import com.planetrealms.proxy.server.downstream.balancing.BalancedServerFinder;
import com.planetrealms.proxy.player.PRProxyPlayer;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * Separates network admission from server selection.
 */
@RequiredArgsConstructor
public class PlayerConnectionRouter {
    private final @NotNull GameServerManager gameServerManager;

    public <S extends GameServer> @Nullable S chooseInitialServer(
            @NotNull PRProxyPlayer player,
            @NotNull GameServerType targetType
    ) {
        final BalancedServerFinder<S> finder = (BalancedServerFinder<S>) targetType.getSorter();
        final List<S> servers = (List<S>) this.getFilteredServers(targetType);

        return finder.findInitialServer(player, servers);
    }

    public <S extends GameServer> @Nullable S chooseServer(
            @NotNull PRProxyPlayer player,
            @NotNull GameServerType serverType,
            @NotNull String @NotNull ... excludedServerIds
    ) {
        final BalancedServerFinder<S> finder = (BalancedServerFinder<S>) serverType.getSorter();
        final List<S> servers = (List<S>) this.getFilteredServers(serverType, excludedServerIds);

        return finder.findServer(player, servers);
    }

    private @NotNull List<GameServer> getFilteredServers(
            @NotNull GameServerType serverType,
            @NotNull String @NotNull ... excludedServerIds
    ) {
        final Set<String> excludeServers = Set.of(excludedServerIds);
        return gameServerManager.findBy(GameServerIndexes.SERVER_TYPE_INDEX, serverType)
                .stream()
                .filter(server -> !excludeServers.contains(server.getServerId()))
                .filter(server -> server.getServerStatus() == GameServerStatus.AVAILABLE)
                .toList();
    }
}