package com.planetrealms.proxy.balancing;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public interface BalancedServerFinder {

    @Nullable RegisteredServer findServer(@NotNull PRProxyPlayer player, @NotNull List<@NotNull ProtocolServerData> servers);
}
