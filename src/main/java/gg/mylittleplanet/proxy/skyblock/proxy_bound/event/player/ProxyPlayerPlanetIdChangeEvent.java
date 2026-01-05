package gg.mylittleplanet.proxy.skyblock.proxy_bound.event.player;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@Getter
@MLPProxyEvent("player_planet_id_change")
public class ProxyPlayerPlanetIdChangeEvent extends ProxyPlayerEvent {
    private final @Nullable UUID newPlanetId;

    public ProxyPlayerPlanetIdChangeEvent(@NotNull UUID playerId,
                                          @Nullable UUID newPlanetId) {
        super(playerId);
        this.newPlanetId = newPlanetId;
    }
}
