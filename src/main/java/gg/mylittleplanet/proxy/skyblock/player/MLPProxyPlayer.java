package gg.mylittleplanet.proxy.skyblock.player;

import gg.mylittleplanet.morphia.annotations.Entity;
import gg.mylittleplanet.morphia.annotations.Id;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerType;
import lombok.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Represents a player in the MLPProxy system.
 * This class is used to store player data in the database and manage player-related operations.
 */
@Entity(value = "proxy_players", useDiscriminator = false)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PUBLIC)
public class MLPProxyPlayer {
    @Id
    private UUID playerId;
    private @Nullable ProxyServerType lastServerType;
    private @Nullable UUID lastPlanetId;
    private @Nullable UUID planetId;

    public MLPProxyPlayer(@NotNull UUID playerId) {
        this.playerId = playerId;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof MLPProxyPlayer that)) return false;
        return playerId.equals(that.playerId);
    }
}
