package gg.mylittleplanet.proxy.skyblock.redirect;

import gg.mylittleplanet.commons.data.DataMapManager;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerType;

import java.util.UUID;

// Contains a UUID -> Previous Server Type map.
public class RedirectedPlayerManager extends DataMapManager<UUID, ProxyServerType> {
}
