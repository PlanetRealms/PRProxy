package gg.mylittleplanet.proxy.skyblock.planet;

import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;

public record ProxyPlanetData(@NotNull UUID planetId,
                              @NotNull Set<@NotNull UUID> planetMembers) {
}
