package com.planetrealms.proxy.server.downstream;

import com.planetrealms.proxy.server.downstream.balancing.impl.social.SocialServerState;
import lombok.*;
import org.jetbrains.annotations.NotNull;

@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class SocialGameServer extends GameServer {
    protected @NotNull SocialServerState activityState = SocialServerState.RESERVE;

    protected SocialGameServer(@NotNull String serverId, @NotNull GameServerType serverType, @NotNull GameServerStatus serverStatus) {
        super(serverId, serverType, serverStatus);
    }
}
