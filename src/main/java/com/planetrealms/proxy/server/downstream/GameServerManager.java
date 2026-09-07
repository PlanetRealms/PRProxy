package com.planetrealms.proxy.server.downstream;

import com.planetrealms.commons.data.indexed.IndexedDataMapManager;

/**
 * Manager for GameServer entities, providing indexed access by server ID, type, status, and social server activity state.
 * Only {@link GameServerType#GAME_SERVERS} will be saved here as the other types don't have any PREvents instance to communicate with this proxy.
 */
public class GameServerManager extends IndexedDataMapManager<String, GameServer> {

    public GameServerManager() {
        super(
                GameServer::getServerId,
                GameServerIndexes.SERVER_TYPE_INDEX,
                GameServerIndexes.SERVER_STATUS_INDEX,
                GameServerIndexes.SOCIAL_SERVER_ACTIVITY_STATE_INDEX
        );
    }
}