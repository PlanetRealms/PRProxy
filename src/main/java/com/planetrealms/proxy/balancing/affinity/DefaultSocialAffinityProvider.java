package com.planetrealms.proxy.balancing.affinity;

import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.player.PRProxyPlayer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Safe fallback until the real friend/member lookup is wired in.
 */
public final class DefaultSocialAffinityProvider implements SocialAffinityProvider {

    @Override
    public int friendsOnServer(
            @NotNull PRProxyPlayer player,
            @NotNull RegisteredServer server
    ) {
        // FIXME no friend system yet!
        return 0;
    }

    @Override
    public int planetMembersOnServer(
            @NotNull PRProxyPlayer player,
            @NotNull RegisteredServer server
    ) {
        final var planetId = player.getPlanetId();
        if (planetId == null) return 0;

        return (int) server.getPlayersConnected().stream()
                .map(p -> PRProxy.INSTANCE.getProxyPlayerManager().getFromCache(p))
                .filter(p -> Objects.equals(p.getPlanetId(), planetId))
                .count();
    }
}