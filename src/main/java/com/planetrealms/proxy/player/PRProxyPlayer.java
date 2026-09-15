package com.planetrealms.proxy.player;

import com.planetrealms.morphia.annotations.Entity;
import com.planetrealms.morphia.annotations.Id;
import com.planetrealms.morphia.annotations.Indexed;
import com.planetrealms.proxy.server.downstream.GameServerType;
import lombok.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Represents a player in the PRProxy system.
 * This class is used to store player data in the database and manage player-related operations.
 */
@Entity(value = "proxy.players", useDiscriminator = false)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PUBLIC)
public class PRProxyPlayer {
    @Id
    private @NotNull UUID playerId;
    @Indexed
    private @NotNull String playerName;
    private @Nullable GameServerType lastServerType;
    private @Nullable UUID lastPlanetId;
    private @Nullable UUID planetId;

    public PRProxyPlayer(@NotNull UUID playerId) {
        this.playerId = playerId;
    }

    /**
     * @return True if we should teleport this player to lobby on join
     */
    public boolean teleportToLobbyOnJoin() {
        if (this.lastServerType == null
                || this.lastServerType != GameServerType.PLANETS
                || this.planetId == null)
            return true;

        return !this.planetId.equals(this.lastPlanetId);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PRProxyPlayer that)) return false;
        return playerId.equals(that.playerId);
    }

    @Override
    public String toString() {
        return "PRProxyPlayer{" +
                "playerId=" + playerId +
                ", lastServerType=" + lastServerType +
                ", lastPlanetId=" + lastPlanetId +
                ", planetId=" + planetId +
                '}';
    }
}
