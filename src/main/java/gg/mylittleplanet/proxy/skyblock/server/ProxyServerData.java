package gg.mylittleplanet.proxy.skyblock.server;

import org.jetbrains.annotations.NotNull;

public record ProxyServerData(@NotNull String serverId,
                              boolean hostMode) {
}
