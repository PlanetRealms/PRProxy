package com.planetrealms.proxy.server;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.commons.data.DataMapManager;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.protocol.server.ProtocolServerType;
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

        if (serverId.equalsIgnoreCase("limbo")) {
            DEBUG_LOGGER.info(DebugSourceImpl.SERVER_ROUTING,
                    "Limbo server is always considered available"
            );
            return INSTANCE.getServer().getServer("limbo").isPresent();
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

    public @NotNull Optional<RegisteredServer> getRegisteredServer(
            @NotNull String serverId
    ) {
        if (!isAvailable(serverId)) return Optional.empty();
        return INSTANCE.getServer().getServer(serverId);
    }

    public @NotNull Optional<RegisteredServer> findBestServer(
            @NotNull PRProxyPlayer player,
            @NotNull ProtocolServerType serverType
    ) {
        List<ProtocolServerData> candidates;
        if (serverType == ProtocolServerType.LIMBO) {
            candidates = INSTANCE.getServer().getServer("limbo")
                    .map(_ -> List.of(new ProtocolServerData(
                            "limbo",
                            ProtocolServerType.LIMBO
                    )))
                    .orElse(Collections.emptyList());
            if (candidates.isEmpty()) {
                DEBUG_LOGGER.error(
                        DebugSourceImpl.SERVER_ROUTING,
                        "Limbo server not found for player " + player.getPlayerId()
                );
            }
        } else {
            candidates = getFilteredServers(serverType);
        }

        DEBUG_LOGGER.info(DebugSourceImpl.SERVER_ROUTING,
                "Finding available " + serverType + " server for "
                        + player.getPlayerId() + "; candidates="
                        + candidates.stream().map(ProtocolServerData::serverId).toList());

        if (candidates.isEmpty()) return Optional.empty();

        BackendServerType backendType = BackendServerType.getServerType(serverType);
        BalancedServerFinder finder = backendType.getSorter();

        if (finder == null) {
            DEBUG_LOGGER.info(DebugSourceImpl.SERVER_ROUTING,
                    "No sorter for " + serverType + "; returning first available server from candidates "
                            + candidates.stream().map(ProtocolServerData::serverId).toList());
            final Optional<RegisteredServer> firstAvailable = candidates.stream()
                    .map(ProtocolServerData::serverId)
                    .map(this::getRegisteredServer)
                    .flatMap(Optional::stream)
                    .findFirst();

            DEBUG_LOGGER.info(DebugSourceImpl.SERVER_ROUTING,
                    "First available server for " + serverType + " is "
                            + firstAvailable.map(RegisteredServer::getServerInfo)
                            .map(info -> info.getName() + " (" + info.getAddress() + ")")
                            .orElse("none"));
            return firstAvailable;
        }

        return Optional.ofNullable(finder.findServer(player, candidates));
    }

    public synchronized @NotNull List<ProtocolServerData> getFilteredServers(
            @NotNull ProtocolServerType serverType
    ) {
        return getValues().stream()
                .filter(data -> data.serverType() == serverType)
                .filter(data -> isAvailable(data.serverId()))
                .filter(data -> INSTANCE.getServer().getServer(data.serverId()).isPresent())
                .toList();
    }
}