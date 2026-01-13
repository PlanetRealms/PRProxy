package gg.mylittleplanet.proxy.balancing;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.protocol.server.ProtocolServerData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public interface BalancedServerFinder {

    @Nullable RegisteredServer findServer(@NotNull UUID playerId, @NotNull List<@NotNull ProtocolServerData> servers);
}
