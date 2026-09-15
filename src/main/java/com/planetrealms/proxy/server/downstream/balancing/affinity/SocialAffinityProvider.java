package com.planetrealms.proxy.server.downstream.balancing.affinity;

import com.planetrealms.proxy.player.PRProxyPlayer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.NotNull;

/**
 * Provides social affinity information for players and servers.
 * <p>
 * This interface is used by the social balancing system to determine
 * how many friends or planet members a player has on a given server.
 */
public interface SocialAffinityProvider {

    /**
     * Returns the number of friends the given player has on the specified server.
     *
     * @param player the player for whom to check friend count
     * @param server the server to check for friends
     * @return the number of friends on the server
     */
    int friendsOnServer(
            @NotNull PRProxyPlayer player,
            @NotNull RegisteredServer server
    );

    /**
     * Returns the number of planet members the given player has on the specified server.
     *
     * @param player the player for whom to check planet member count
     * @param server the server to check for planet members
     * @return the number of planet members on the server
     */
    int planetMembersOnServer(
            @NotNull PRProxyPlayer player,
            @NotNull RegisteredServer server
    );
}