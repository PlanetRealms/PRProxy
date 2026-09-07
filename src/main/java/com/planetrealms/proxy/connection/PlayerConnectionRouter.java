package com.planetrealms.proxy.connection;

import com.planetrealms.proxy.server.downstream.balancing.BalancedServerFinder;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.proxy.server.downstream.GameServerIndexes;
import com.planetrealms.proxy.server.downstream.GameServerManager;
import com.planetrealms.proxy.server.downstream.GameServerType;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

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
        final Set<S> servers = (Set<S>) this.getFilteredServers(targetType);

        return finder.findInitialServer(player, servers);
    }

    public <S extends GameServer> @Nullable S chooseServer(
            @NotNull PRProxyPlayer player,
            @NotNull GameServerType serverType
    ) {
        final BalancedServerFinder<S> finder = (BalancedServerFinder<S>) serverType.getSorter();
        final Set<S> servers = (Set<S>) this.getFilteredServers(serverType);

        return finder.findServer(player, servers);
    }

    private @NotNull Set<GameServer> getFilteredServers(
            @NotNull GameServerType serverType
    ) {
        return gameServerManager.findBy(GameServerIndexes.SERVER_TYPE_INDEX, serverType);
    }
}