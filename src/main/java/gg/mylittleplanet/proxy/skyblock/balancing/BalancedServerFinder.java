package gg.mylittleplanet.proxy.skyblock.balancing;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public interface BalancedServerFinder {

    @Nullable RegisteredServer findServer(@NotNull UUID playerId, @NotNull List<@NotNull ProxyServerData> servers);
}
