package com.planetrealms.proxy.server;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.commons.data.DataMapManager;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

public class BackendServerManager extends DataMapManager<String, ProtocolServerData> {

    public @NotNull Optional<@NotNull RegisteredServer> findBestServer(@NotNull PRProxyPlayer player, @NotNull ProtocolServerType serverType) {
        final List<ProtocolServerData> available = this.getFilteredServers(serverType);
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Finding best server for player " + player.getPlayerId() + " of type " + serverType +
                        " All servers: " + this.getKeys() + ". Available servers: " + available.stream()
                        .map(ProtocolServerData::serverId)
                        .toList()
        );
        if (available.isEmpty())
            return Optional.empty();

        final var backendServerType = BackendServerType.getServerType(serverType);

        return Optional.ofNullable(
                backendServerType.getSorter()
                        .findServer(player, available)
        );
    }

    public @NotNull List<@NotNull ProtocolServerData> getFilteredServers(@NotNull ProtocolServerType serverType) {
        return this.getValues()
                .stream()
                .filter(server -> server.serverType() == serverType)
                .toList();
    }
}
