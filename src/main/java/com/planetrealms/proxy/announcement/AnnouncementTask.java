package com.planetrealms.proxy.announcement;

import com.planetrealms.proxy.PRProxy;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.scheduler.ScheduledTask;
import org.jetbrains.annotations.NotNull;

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

        final List<AnnouncementsConfig.Announcement> entries = AnnouncementsConfig.ENTRIES.get();
        if (entries.isEmpty()) return;

        final int intervalSeconds = AnnouncementsConfig.INTERVAL_SECONDS.get();
        if (intervalSeconds <= 0) {
            plugin.getLogger().warn("Announcement interval must be greater than zero; announcements are disabled.");
            return;
        }

        final AtomicInteger nextIndex = new AtomicInteger();
        this.task = plugin.getServer().getScheduler()
                .buildTask(plugin, () -> {
                    final Collection<Player> players = plugin.getServer().getAllPlayers();
                    if (players.isEmpty())
                        return;

                    final AnnouncementsConfig.Announcement announcement = entries.get(
                            nextIndex.getAndUpdate(index -> (index + 1) % entries.size())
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
}
