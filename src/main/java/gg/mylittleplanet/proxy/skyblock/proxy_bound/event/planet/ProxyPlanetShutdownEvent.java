package gg.mylittleplanet.proxy.skyblock.proxy_bound.event.planet;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Event sent by subservers when a planet is unloaded.
 */
@MLPProxyEvent("planet_shutdown")
public class ProxyPlanetShutdownEvent extends ProxyPlanetEvent {

    public ProxyPlanetShutdownEvent(@NotNull UUID planetId) {
        super(planetId);
    }
}
