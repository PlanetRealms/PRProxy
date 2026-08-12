package com.planetrealms.proxy.balancing.affinity;

import com.planetrealms.proxy.player.PRProxyPlayer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.NotNull;

/**
 * Supplies social affinity for a player and candidate server.
 * Counts should represent players currently connected to that server.
 */
public interface SocialAffinityProvider {

    int friendsOnServer(
            @NotNull PRProxyPlayer player,
            @NotNull RegisteredServer server
    );

    int planetMembersOnServer(
            @NotNull PRProxyPlayer player,
            @NotNull RegisteredServer server
    );
}