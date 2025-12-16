package gg.mylittleplanet.proxy.skyblock.proxy_bound.event.player;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerType;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * This event is a proxy-bound one sent when the backend needs to send someone
 * to another server type.
 */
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
