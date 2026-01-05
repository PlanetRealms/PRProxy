package gg.mylittleplanet.proxy.skyblock.proxy_bound.event.player;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@Getter
@MLPProxyEvent("player_disconnect_handled")
public class ProxyPlayerDisconnectHandledEvent extends ProxyPlayerEvent {
    private final @Nullable UUID lastPlanetId;

    public ProxyPlayerDisconnectHandledEvent(@NotNull UUID playerId,
                                             @Nullable UUID lastPlanetId) {
        super(playerId);
        this.lastPlanetId = lastPlanetId;
    }
}
