package gg.mylittleplanet.proxy.skyblock.backend_bound.event;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import gg.mylittleplanet.proxy.skyblock.proxy_bound.event.player.ProxyPlayerEvent;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * This is the response event sent to backends, when the proxy
 * has determined which server to send a player to.
 * This is fired only when a ProxyPlayerRedirectEvent is called from a backend.
 */
@Getter
@MLPProxyEvent("player_redirect_response")
public class ProxyPlayerRedirectResponseEvent extends ProxyPlayerEvent {
    private final @Nullable String targetServer;

    public ProxyPlayerRedirectResponseEvent(@NotNull UUID playerId, @Nullable String targetServer) {
        super(playerId);
        this.targetServer = targetServer;
    }
}
