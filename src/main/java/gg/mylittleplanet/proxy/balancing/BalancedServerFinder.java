package gg.mylittleplanet.proxy.balancing;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import gg.mylittleplanet.protocol.server.ProtocolServerData;
import gg.mylittleplanet.proxy.player.MLPProxyPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public interface BalancedServerFinder {

    @Nullable RegisteredServer findServer(@NotNull MLPProxyPlayer player, @NotNull List<@NotNull ProtocolServerData> servers);
}
