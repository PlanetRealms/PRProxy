package com.planetrealms.proxy.announcement;

import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.protocol.sound.PRSound;
import com.planetrealms.proxy.announcement.AnnouncementsConfig;
import com.planetrealms.proxy.PRProxy;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.scheduler.ScheduledTask;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Broadcasts one configured announcement at a time, cycling through the list.
 */
public class AnnouncementTask {
    private final PRProxy plugin;
    private final AnnouncementsConfig config;
    private final Runnable reloadCallback = this::start;
    private ScheduledTask task;

    public AnnouncementTask(@NotNull PRProxy plugin) {
        this.plugin = plugin;
        this.config = (AnnouncementsConfig) plugin.getRegisteredConfigs().get(AnnouncementsConfig.class);
        this.config.onReload(reloadCallback);
    }

    /**
     * Rebuilds the announcement list and restarts the timer after configuration reloads.
     */
    public void start() {
        this.cancelTask();

        final List<AnnouncementsConfig.Entry> entries = AnnouncementsConfig.ENTRIES.get();
        if (entries == null || entries.isEmpty())
            return;

        final int intervalSeconds = AnnouncementsConfig.INTERVAL_SECONDS.get();
        if (intervalSeconds <= 0) {
            plugin.getLogger().warn("Announcement interval must be greater than zero; announcements are disabled.");
            return;
        }

        final List<Announcement> announcements = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            final AnnouncementsConfig.Entry entry = entries.get(i);
            final String text = entry.message();
            final String soundId = entry.soundId();
            if ((text == null || text.isBlank()) && (soundId == null || soundId.isBlank()))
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
            if (soundId != null && !soundId.isBlank()) {
                try {
                    if (!Float.isFinite(entry.volume()) || entry.volume() < 0
                            || !Float.isFinite(entry.pitch()) || entry.pitch() <= 0)
                        throw new IllegalArgumentException("Volume must be non-negative and pitch must be positive");

                    sound = new PRSound(Key.key(soundId), entry.volume(), entry.pitch());
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warn("Invalid sound in announcement entry {}; playing without sound.", i + 1, e);
                }
            }

            if (message == null && sound == null)
                continue;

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
