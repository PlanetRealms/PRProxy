package gg.mylittleplanet.proxy.skyblock.proxy_bound.event.planet;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import gg.mylittleplanet.proxy.skyblock.planet.ProxyPlanetData;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Event sent by subservers when a planet is updated.
 */
@MLPProxyEvent("planet_update")
@Getter
public class ProxyPlanetUpdateEvent extends ProxyPlanetEvent {
    private final @NotNull ProxyPlanetData planetData;

    public ProxyPlanetUpdateEvent(@NotNull UUID planetId, @NotNull ProxyPlanetData planetData) {
        super(planetId);
        this.planetData = planetData;
    }
}
