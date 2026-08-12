package com.planetrealms.proxy.planet;

import com.planetrealms.commons.data.DataMapManager;
import com.planetrealms.protocol.planet.ProtocolPlanetData;
import com.planetrealms.protocol.server.ProtocolServerData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class ProxyPlanetManager extends DataMapManager<String, Set<ProtocolPlanetData>> {

    /**
     * Adds a planet to the set of planets associated with the given key.
     *
     * @param key   the key to associate with the planet
     * @param value the planet data to add
     * @return true if the planet was added, false if it was already present and was replaced
     */
    public boolean add(@NotNull String key, @NotNull ProtocolPlanetData value) {
        final Set<ProtocolPlanetData> set = this.getOrAdd(key, HashSet::new);

        // First remove any existing planet with the same ID
        final boolean removedOld = set.removeIf(existingPlanet -> existingPlanet.planetId().equals(value.planetId()));

        // Then add the new planet data
        set.add(value);

        return !removedOld;
    }

    /**
     * Removes a planet from the set of planets associated with the given key.
     * If the set becomes empty, the key is removed from the map.
     *
     * @param key   the key to remove the planet from
     * @param value the planet ID to remove
     * @return true if the planet was removed, false if it was not found
     */
    public boolean removeByPlanetId(@NotNull String key, @NotNull UUID value) {
        final Set<ProtocolPlanetData> planets = this.get(key);
        if (planets == null)
            return false; // No planets associated with the key

        final boolean removed = planets.removeIf(planetData -> planetData.planetId().equals(value));
        if (planets.isEmpty())
            this.remove(key); // Remove the key if no planets are left
        return removed;
    }

    /**
     * Returns the server name associated with the given planet ID.
     *
     * @param value the UUID of the planet
     * @return the server name if found, or null if no server is managing the planet
     */
    public @Nullable String getServerByPlanetId(@NotNull UUID value) {
        return this.getKeys().stream()
                .filter(key -> this.get(key).stream()
                        .anyMatch(planetData -> planetData.planetId().equals(value)))
                .findFirst()
                .orElse(null);
    }


    public @Nullable ProtocolPlanetData getPlanetById(@NotNull UUID value) {
        return this.getValues().stream()
                .flatMap(Set::stream)
                .filter(planetData -> planetData.planetId().equals(value))
                .findFirst()
                .orElse(null);
    }
}
