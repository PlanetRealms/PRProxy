package com.planetrealms.proxy.server.downstream;

import com.planetrealms.commons.data.indexed.DataIndex;
import com.planetrealms.proxy.server.downstream.balancing.impl.social.SocialServerState;
import lombok.experimental.UtilityClass;

@UtilityClass
public class GameServerIndexes {
    public static final DataIndex<GameServer, GameServerType> SERVER_TYPE_INDEX =
            DataIndex.ofImmutable(
                    "serverType",
                    GameServer::getServerType
            );

    public static final DataIndex<GameServer, GameServerStatus> SERVER_STATUS_INDEX =
            DataIndex.ofMutable(
                    "serverStatus",
                    GameServer::getServerStatus,
                    (backendServer, newStatus) -> backendServer.serverStatus = newStatus
            );

    public static final DataIndex<SocialGameServer, SocialServerState> SOCIAL_SERVER_ACTIVITY_STATE_INDEX =
            DataIndex.ofMutable(
                    "activityState",
                    SocialGameServer::getActivityState,
                    (socialGameServer, newState) -> socialGameServer.activityState = newState
            );
}
