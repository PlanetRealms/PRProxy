package gg.mylittleplanet.proxy.skyblock.backend_bound.event;

import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

@Getter
@MLPProxyEvent("player_pre_connect")
public class ProxyPlayerPreConnectEvent extends ProxyPlayerConnectionEvent {
    private final @Nullable String previousServer;
    private final @NotNull String targetServer;

    public ProxyPlayerPreConnectEvent(@NotNull UUID playerId,
                                      @NotNull String playerName,
                                      @Nullable String previousServer,
                                      @NotNull String targetServer) {
        super(playerId, playerName);
        this.previousServer = previousServer;
        this.targetServer = targetServer;
    }
}
