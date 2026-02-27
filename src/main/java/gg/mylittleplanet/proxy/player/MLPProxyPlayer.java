package gg.mylittleplanet.proxy.player;

import gg.mylittleplanet.morphia.annotations.Entity;
import gg.mylittleplanet.morphia.annotations.Id;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import lombok.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Represents a player in the MLPProxy system.
 * This class is used to store player data in the database and manage player-related operations.
 */
@Entity(value = "proxy.players", useDiscriminator = false)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PUBLIC)
public class MLPProxyPlayer {
    @Id
    private @NotNull UUID playerId;
    private @Nullable ProtocolServerType lastServerType;
    private @Nullable UUID lastPlanetId;
    private @Nullable UUID planetId;

    public MLPProxyPlayer(@NotNull UUID playerId) {
        this.playerId = playerId;
    }

    /**
     * FIXME get a better name for this method
     * @return Whether we should teleport this player to lobby on join
     */
    public boolean isTeleportToLobby() {
        if (this.lastServerType == null
                || this.lastServerType != ProtocolServerType.PLANETS
                || this.planetId == null)
            return true;

        return !this.planetId.equals(this.lastPlanetId);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof MLPProxyPlayer that)) return false;
        return playerId.equals(that.playerId);
    }

    @Override
    public String toString() {
        return "MLPProxyPlayer{" +
                "playerId=" + playerId +
                ", lastServerType=" + lastServerType +
                ", lastPlanetId=" + lastPlanetId +
                ", planetId=" + planetId +
                '}';
    }
}
