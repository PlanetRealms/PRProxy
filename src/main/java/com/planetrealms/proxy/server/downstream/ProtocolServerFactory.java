package com.planetrealms.proxy.server.downstream;

import com.planetrealms.protocol.server.ProtocolServerData;
import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;

@UtilityClass
public class ProtocolServerFactory {
    
    public static @NotNull GameServer fromProtocol(@NotNull final ProtocolServerData protocolServerData, @NotNull final GameServerStatus status) {
        final GameServerType serverType = GameServerType.fromProtocol(protocolServerData.serverType());
        if (serverType.isSocial()) {
            return new SocialGameServer(
                    protocolServerData.serverId(),
                    serverType,
                    status
            );
        }

        return new GameServer(
                protocolServerData.serverId(),
                GameServerType.fromProtocol(protocolServerData.serverType()),
                status
        );
    }
}
