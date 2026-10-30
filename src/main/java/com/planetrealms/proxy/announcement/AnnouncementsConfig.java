package com.planetrealms.proxy.announcement;

import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.protocol.sound.PRSound;
import com.planetrealms.proxy.config.ConfigProperty;
import com.planetrealms.proxy.config.ConfigPropertyClass;
import net.kyori.adventure.key.Key;

import java.util.ArrayList;
import java.util.List;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class AnnouncementsConfig extends ConfigPropertyClass {

    public AnnouncementsConfig() {
        super(
                INSTANCE,
                INSTANCE.getLogger(),
                INSTANCE.getDataDir(),
                "announcements.yml"
        );
    }

    public static final ConfigProperty<Integer> INTERVAL_SECONDS = new ConfigProperty<>(Integer.class, "interval-seconds");
    public static final ConfigProperty<List<AnnouncementMessage>> ENTRIES = new ConfigProperty<>(
            new String[]{"entries"},
            node -> {
                final List<AnnouncementMessage> entries = new ArrayList<>();
                for (var entry : node.childrenList()) {
                    final var sound = entry.node("sound");
                    entries.add(new AnnouncementMessage(
                            ColorUtils.color(entry.node("message").getString()),
                            new PRSound(
                                    Key.key(sound.node("id").getString()),
                                    sound.node("volume").getFloat(1.0f),
                                    sound.node("pitch").getFloat(1.0f)
                            )
                    ));
                }
                return List.copyOf(entries);
            }
    );
}
