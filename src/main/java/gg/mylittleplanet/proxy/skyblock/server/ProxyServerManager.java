package gg.mylittleplanet.proxy.skyblock.server;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.commons.data.DataMapManager;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class ProxyServerManager extends DataMapManager<String, ProxyServerData> {

    public @NotNull Optional<@NotNull RegisteredServer> findBestServer(@NotNull Player player, @NotNull ProxyServerType serverType) {
        final List<ProxyServerData> available = this.getFilteredServers(serverType);
        if (available.isEmpty())
            return Optional.empty();

        return Optional.ofNullable(serverType.getServerSorter().findServer(player.getUniqueId(), available));
    }

    public @NotNull List<@NotNull ProxyServerData> getFilteredServers(@NotNull ProxyServerType serverType) {
        return List.copyOf(this.getValues())
                .stream()
                .filter(server -> server.serverType() == serverType)
                .toList();
    }
}
