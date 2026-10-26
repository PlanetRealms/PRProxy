package com.planetrealms.proxy.announcement;

import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.protocol.sound.PRSound;
import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.PRProxy;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Broadcasts one configured announcement at a time, cycling through the list.
 */
public class AnnouncementTask {
    private final PRProxy plugin;
    private final PRConfig config;
    private final Runnable reloadCallback = this::start;
    private ScheduledTask task;

    public AnnouncementTask(@NotNull PRProxy plugin) {
        this.plugin = plugin;
        this.config = (PRConfig) plugin.getRegisteredConfigs().get(PRConfig.class);
        this.config.onReload(reloadCallback);
    }

    /**
     * Rebuilds the announcement list and restarts the timer after configuration reloads.
     */
    public void start() {
        this.cancelTask();

        final List<Map<String, String>> entries = PRConfig.Announcements.ENTRIES.get();
        if (entries == null || entries.isEmpty())
            return;

        final int intervalSeconds = PRConfig.Announcements.INTERVAL_SECONDS.get();
        if (intervalSeconds <= 0) {
            plugin.getLogger().warn("Announcement interval must be greater than zero; announcements are disabled.");
            return;
        }

        final List<Announcement> announcements = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            final Map<String, String> entry = entries.get(i);
            if (entry == null)
                continue;

            final String text = entry.get("message");
            final String soundKey = entry.get("sound");
            if ((text == null || text.isBlank()) && (soundKey == null || soundKey.isBlank()))
                continue;

            Component message = null;
            if (text != null && !text.isBlank()) {
                try {
                    message = ColorUtils.color(text);
                } catch (RuntimeException e) {
                    plugin.getLogger().warn("Invalid message in announcement entry {}; skipping it.", i + 1, e);
                    continue;
                }
            }

            PRSound sound = null;
            if (soundKey != null && !soundKey.isBlank()) {
                try {
                    sound = plugin.getSounds().get(soundKey);
                } catch (RuntimeException e) {
                    plugin.getLogger().warn("Unknown sound '{}' in announcement entry {}; playing without sound.", soundKey, i + 1);
                }
            }

            announcements.add(new Announcement(message, sound));
        }

        if (announcements.isEmpty())
            return;

        final AtomicInteger nextIndex = new AtomicInteger();
        this.task = plugin.getServer().getScheduler()
                .buildTask(plugin, () -> {
                    final Collection<Player> players = plugin.getServer().getAllPlayers();
                    if (players.isEmpty())
                        return;

                    final Announcement announcement = announcements.get(
                            nextIndex.getAndUpdate(index -> (index + 1) % announcements.size())
                    );
                    for (Player player : players) {
                        if (announcement.message() != null)
                            player.sendMessage(announcement.message());
                        if (announcement.sound() != null)
                            announcement.sound().play(player);
                    }
                })
                .delay(intervalSeconds, TimeUnit.SECONDS)
                .repeat(intervalSeconds, TimeUnit.SECONDS)
                .schedule();
    }

    public void stop() {
        this.cancelTask();
        this.config.removeReloadCallback(reloadCallback);
    }

    private void cancelTask() {
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }
    }

    private record Announcement(@Nullable Component message, @Nullable PRSound sound) {
    }
}
