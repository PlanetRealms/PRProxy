package gg.mylittleplanet.proxy.skyblock.proxy_bound.event;

import gg.mylittleplanet.proxy.core.ProxyEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * This represents an event sent from backend to broadcast a message to all players.
 */
@RequiredArgsConstructor
@MLPProxyEvent("broadcast")
@Getter
public class ProxyBroadcastEvent extends ProxyEvent {
    private final String message;
}
