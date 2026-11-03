package com.planetrealms.proxy.booster;

import com.planetrealms.morphia.annotations.Entity;
import com.planetrealms.morphia.annotations.Id;
import com.planetrealms.protocol.booster.BoosterType;
import com.planetrealms.protocol.booster.ProtocolBooster;
import com.planetrealms.protocol.data.ProtocolConvertible;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.UUID;

/** The existing global "boosters" collection, now persisted exclusively by PRProxy. */
@Entity(value = "boosters", useDiscriminator = false)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@NotNullByDefault
public class GlobalBooster implements ProtocolConvertible<ProtocolBooster> {
    @Id
    private UUID uuid;
    private String type;
    private float multiplier;
    private long startTime;
    private long expireTime;

    @Override
    public ProtocolBooster toProtocol() {
        return new ProtocolBooster(this.uuid, BoosterType.valueOf(this.type), this.multiplier, this.startTime, this.expireTime);
    }

    public static GlobalBooster fromProtocol(ProtocolBooster booster) {
        return new GlobalBooster(
                booster.getUuid(), 
                booster.getType().name(), 
                booster.getMultiplier(),
                booster.getStartTime(), 
                booster.getExpireTime()
        );
    }
}
