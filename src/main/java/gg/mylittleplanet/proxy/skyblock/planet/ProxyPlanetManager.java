package gg.mylittleplanet.proxy.skyblock.planet;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.commons.data.DataMapManager;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

public class ProxyPlanetManager extends DataMapManager<String, Set<ProxyPlanetData>> {

    /**
     * Adds a planet to the set of planets associated with the given key.
     *
     * @param key   the key to associate with the planet
     * @param value the planet data to add
     * @return true if the planet was added, false if it was already present and was replaced
     */
    public boolean add(@NotNull String key, @NotNull ProxyPlanetData value) {
        final Set<ProxyPlanetData> set = this.getOrAdd(key, HashSet::new);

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
        final Set<ProxyPlanetData> planets = this.get(key);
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

    /**
     * Returns the server if it contains the supplied player UUID as a member of a planet.
     *
     * @param playerId Player ID to check
     * @param serverType Server type to check against
     * @return the server if found, or null if no planet matches
     */
    public @Nullable RegisteredServer getServerByMembers(@NotNull UUID playerId, @NotNull ProxyServerType serverType) {
        final ProxyPlanetData planetData = this.getPlanetDataByMembers(playerId);
        // first, let's check the planet data, and see if there's online members in the same server type
        if (planetData != null) {
            RegisteredServer server = null;
            for (UUID partner : planetData.planetMembers()) {
                if (partner.equals(playerId)) continue;

                final Player partnerPlayer = INSTANCE.getProxy().getPlayer(partner)
                        .orElse(null);
                if (partnerPlayer == null) continue;

                final RegisteredServer possibleServer = partnerPlayer
                        .getCurrentServer()
                        .orElseThrow()
                        .getServer();

                if (INSTANCE.getProxyServerManager().get(possibleServer.getServerInfo().getName()).serverType() == serverType) {
                    // found a server that matches server type, no need to check further
                    server = possibleServer;
                    break;
                }
            }

            return server;
        }

        return null;
    }

    /**
     * Returns the planet data if it contains the supplied player UUID as a member.
     *
     * @param playerId Player ID to check
     * @return the planet data if found, or null if no planet matches
     */
    public @Nullable ProxyPlanetData getPlanetDataByMembers(@NotNull UUID playerId) {
        return this.getMap().values()
                .stream()
                .flatMap(Collection::stream)
                .filter(entry -> entry.planetMembers().contains(playerId))
                .findFirst()
                .orElse(null);
    }
}
