package com.planetrealms.proxy.announcement;

import com.planetrealms.proxy.config.ConfigProperty;
import com.planetrealms.proxy.config.ConfigPropertyClass;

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
    public static final ConfigProperty<List<Entry>> ENTRIES = new ConfigProperty<>(
            new String[]{"entries"},
            node -> {
                final List<Entry> entries = new ArrayList<>();
                for (var entry : node.childrenList()) {
                    final var sound = entry.node("sound");
                    entries.add(new Entry(
                            entry.node("message").getString(),
                            sound.node("id").getString(),
                            sound.node("volume").getFloat(1.0f),
                            sound.node("pitch").getFloat(1.0f)
                    ));
                }
                return List.copyOf(entries);
            }
    );

    public record Entry(String message, String soundId, float volume, float pitch) {
    }
}
