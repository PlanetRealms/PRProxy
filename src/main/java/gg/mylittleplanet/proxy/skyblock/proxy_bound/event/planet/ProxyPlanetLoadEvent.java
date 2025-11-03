package gg.mylittleplanet.proxy.skyblock.proxy_bound.event.planet;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import gg.mylittleplanet.proxy.skyblock.planet.ProxyPlanetData;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Event sent by subservers when a planet is loaded.
 */
@MLPProxyEvent("planet_load")
@Getter
public class ProxyPlanetLoadEvent extends ProxyPlanetEvent {
    private final @NotNull ProxyPlanetData planetData;

    public ProxyPlanetLoadEvent(@NotNull UUID planetId, @NotNull ProxyPlanetData planetData) {
        super(planetId);
        this.planetData = planetData;
    }
}
