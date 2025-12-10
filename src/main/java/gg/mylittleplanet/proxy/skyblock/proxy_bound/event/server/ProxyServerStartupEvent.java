package gg.mylittleplanet.proxy.skyblock.proxy_bound.event.server;

import gg.mylittleplanet.proxy.core.ProxyEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerData;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * This server is sent from the backends to the proxy when a server is starting.
 */
@MLPProxyEvent("server_startup")
@RequiredArgsConstructor
@Getter
public class ProxyServerStartupEvent extends ProxyEvent {
    private final @NotNull ProxyServerData serverData;
}
