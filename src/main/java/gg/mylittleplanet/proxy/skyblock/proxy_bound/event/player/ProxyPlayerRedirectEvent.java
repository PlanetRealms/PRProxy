package gg.mylittleplanet.proxy.skyblock.proxy_bound.event.player;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerType;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@Getter
@MLPProxyEvent("player_redirect")
public class ProxyPlayerRedirectEvent extends ProxyPlayerEvent {
    private final @NotNull ProxyServerType serverType;
    private final boolean sendToServer;

    public ProxyPlayerRedirectEvent(@NotNull UUID playerId,
                                    @NotNull ProxyServerType serverType,
                                    boolean sendToServer) {
        super(playerId);
        this.serverType = serverType;
        this.sendToServer = sendToServer;
    }
}
