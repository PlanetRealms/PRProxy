package gg.mylittleplanet.proxy.redirect;

import gg.mylittleplanet.commons.data.DataMapManager;
import gg.mylittleplanet.protocol.server.ProtocolServerType;

import java.util.UUID;

// Contains a UUID -> Previous Server Type map.
public class RedirectedPlayerManager extends DataMapManager<UUID, ProtocolServerType> {
}
