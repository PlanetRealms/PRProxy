package gg.mylittleplanet.proxy.skyblock.proxy_bound.event.server;

import gg.mylittleplanet.proxy.core.ProxyEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;

/**
 * This server is sent from the backends to the proxy when a server is shutting down.
 */
@MLPProxyEvent("server_shutdown")
@RequiredArgsConstructor
@Getter
public class ProxyServerShutdownEvent extends ProxyEvent {
    private final @NotNull Set<@NotNull UUID> players;
}
