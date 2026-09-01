package com.planetrealms.proxy.server;

import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.PRConfig;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.commons.data.DataMapManager;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.proxy.balancing.BalancedServerFinder;
import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class BackendServerManager extends DataMapManager<String, ProtocolServerData> {
    private final Map<String, BackendServerAvailability> availability = new ConcurrentHashMap<>();

    @Override
    public synchronized boolean add(
            @NotNull String serverId,
            @NotNull ProtocolServerData data
    ) {
        boolean added = super.add(serverId, data);
        availability.put(serverId, BackendServerAvailability.AVAILABLE);
        DEBUG_LOGGER.info(DebugSourceImpl.BACKEND_PING,
                "Registered backend metadata for " + serverId
                        + " as " + data.serverType()
                        + "; availability=AVAILABLE");
        return added;
    }

    @Override
    public synchronized boolean remove(@NotNull String serverId) {
        availability.remove(serverId);
        boolean removed = super.remove(serverId);
        if (removed) {
            DEBUG_LOGGER.info(DebugSourceImpl.BACKEND_PING,
                    "Removed backend metadata for " + serverId);
        }
        return removed;
    }

    public void markUnavailable(@NotNull String serverId) {
        if (!has(serverId)) return;
        BackendServerAvailability previous = availability.put(
                serverId,
                BackendServerAvailability.UNAVAILABLE
        );
        if (previous != BackendServerAvailability.UNAVAILABLE) {
            DEBUG_LOGGER.info(DebugSourceImpl.BACKEND_PING,
                    "Marked backend " + serverId + " UNAVAILABLE");
        }
    }

    public void markAvailable(@NotNull String serverId) {
        if (!has(serverId)) return;
        BackendServerAvailability previous = availability.put(
                serverId,
                BackendServerAvailability.AVAILABLE
        );
        if (previous != BackendServerAvailability.AVAILABLE) {
            DEBUG_LOGGER.info(DebugSourceImpl.BACKEND_PING,
                    "Marked backend " + serverId + " AVAILABLE again");
        }
    }

    public boolean isAvailable(@NotNull String serverId) {
        // FIXME better source!
        DEBUG_LOGGER.info(DebugSourceImpl.SERVER_ROUTING,
                "Checking availability for backend " + serverId
                        + "; availability=" + availability.get(serverId));

        if (serverId.equalsIgnoreCase(PRConfig.LIMBO_ID.get())) {
            DEBUG_LOGGER.info(DebugSourceImpl.SERVER_ROUTING,
                    "Limbo server is always considered available"
            );
            return INSTANCE.getServer().getServer(PRConfig.LIMBO_ID.get()).isPresent();
        }

        return availability.getOrDefault(
                serverId,
                BackendServerAvailability.UNAVAILABLE
        ) == BackendServerAvailability.AVAILABLE;
    }

    public @NotNull BackendServerAvailability getAvailability(
            @NotNull String serverId
    ) {
        return availability.getOrDefault(
                serverId,
                BackendServerAvailability.UNAVAILABLE
        );
    }

    public @NotNull Map<String, BackendServerAvailability> getAvailabilitySnapshot() {
        return Map.copyOf(availability);
    }

    // FIXME have a method of this sort instead of using the velocity API directly, so that we can filter out unavailable servers
    public @NotNull Optional<RegisteredServer> getRegisteredServer(
            @NotNull String serverId
    ) {
        if (!isAvailable(serverId)) return Optional.empty();
        return INSTANCE.getServer().getServer(serverId);
    }

    public Optional<RegisteredServer> findBestServer(
            @NotNull PRProxyPlayer player,
            @NotNull BackendServerType serverType
    ) {
        BalancedServerFinder finder = serverType.getSorter();

        List<ProtocolServerData> servers = getFilteredServers(serverType);

        System.out.println("SERVER TYPE = " + serverType);
        System.out.println("FINDER = " + finder);
        
        return Optional.ofNullable(
                finder.findServer(player, servers)
        );
    }

    public Optional<RegisteredServer> findBestInitialServer(
            @NotNull PRProxyPlayer player,
            @NotNull BackendServerType serverType
    ) {
        BalancedServerFinder finder = serverType.getSorter();

        List<ProtocolServerData> servers = getFilteredServers(serverType);

        return Optional.ofNullable(
                finder.findInitialServer(player, servers)
        );
    }

    public synchronized @NotNull List<ProtocolServerData> getFilteredServers(
            @NotNull BackendServerType serverType
    ) {
        return getValues().stream()
                .filter(data -> BackendServerType.getServerType(data.serverType()) == serverType)
                .filter(data -> this.isAvailable(data.serverId()))
                .filter(data -> INSTANCE.getServer().getServer(data.serverId()).isPresent())
                .toList();
    }

    public int getActiveNetworkPlayerCount() {
        return this.getValues().stream()
                .filter(data -> data.serverType() != ProtocolServerType.LIMBO)
                .mapToInt(data -> INSTANCE.getServer().getServer(data.serverId())
                        .map(server -> server.getPlayersConnected().size())
                        .orElse(0))
                .sum();
    }
}