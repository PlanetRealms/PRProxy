package gg.mylittleplanet.proxy.server;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.commons.data.DataMapManager;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.protocol.server.ProtocolServerData;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;

public class BackendServerManager extends DataMapManager<String, ProtocolServerData> {

    public @NotNull Optional<@NotNull RegisteredServer> findBestServer(@NotNull Player player, @NotNull ProtocolServerType serverType) {
        final List<ProtocolServerData> available = this.getFilteredServers(serverType);
        DEBUG_LOGGER.info(
                DebugSourceImpl.PLAYER_CONNECTION,
                "Finding best server for player " + player.getUsername() + " of type " + serverType +
                        " All servers: " + this.getKeys() + ". Available servers: " + available.stream()
                        .map(ProtocolServerData::serverId)
                        .toList()
        );
        if (available.isEmpty())
            return Optional.empty();

        final var backendServerType = BackendServerType.getServerType(serverType);

        return Optional.ofNullable(
                backendServerType.getSorter()
                        .findServer(player.getUniqueId(), available)
        );
    }

    public @NotNull List<@NotNull ProtocolServerData> getFilteredServers(@NotNull ProtocolServerType serverType) {
        return this.getValues()
                .stream()
                .filter(server -> server.serverType() == serverType)
                .toList();
    }
}
