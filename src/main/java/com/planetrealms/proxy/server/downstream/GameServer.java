package com.planetrealms.proxy.server.downstream;

import com.planetrealms.proxy.PRProxy;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import lombok.*;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@ToString
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class GameServer {
    
    @EqualsAndHashCode.Include
    private final @NotNull String serverId;

    private final @NotNull GameServerType serverType;

    protected @NotNull GameServerStatus serverStatus;

    public @NotNull Optional<@NotNull RegisteredServer> getRegisteredServer() {
        return PRProxy.INSTANCE.getServer().getServer(this.serverId);
    }
}
