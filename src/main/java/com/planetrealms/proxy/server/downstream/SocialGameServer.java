package com.planetrealms.proxy.server.downstream;

import com.planetrealms.proxy.balancing.impl.social.SocialServerState;
import lombok.*;
import org.jetbrains.annotations.NotNull;

@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
public class SocialGameServer extends GameServer {
    private @NotNull SocialServerState activityState = SocialServerState.UNKNOWN;

    protected SocialGameServer(@NotNull String serverId, @NotNull GameServerType serverType, @NotNull GameServerStatus serverStatus) {
        super(serverId, serverType, serverStatus);
    }
}
