package gg.mylittleplanet.proxy.skyblock.proxy_bound.event.player;

import gg.mylittleplanet.protocol.sound.MLPSound;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@Getter
@MLPProxyEvent("player_planet_id_change")
public class ProxyPlayerPlaySoundEvent extends ProxyPlayerEvent {
    private final @NotNull MLPSound sound;

    public ProxyPlayerPlaySoundEvent(@NotNull UUID playerId, @NotNull MLPSound sound) {
        super(playerId);
        this.sound = sound;
    }
}
