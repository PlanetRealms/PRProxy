package gg.mylittleplanet.proxy.skyblock.backend_bound.event;

import gg.mylittleplanet.proxy.core.ProxyEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;

/**
 * This event is sent from the proxy to request information from all the online servers.
 */
@MLPProxyEvent("request_server_info")
public class ProxyRequestServerInfoEvent extends ProxyEvent {

}
