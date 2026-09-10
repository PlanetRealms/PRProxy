package com.planetrealms.proxy.player.connection.queue;

import com.planetrealms.commons.utils.ColorUtils;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.scheduler.Scheduler;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.List;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * Periodically updates every queued player's displayed queue position.
 */
@RequiredArgsConstructor
public class QueuePosNotifyTask {
    private static final Duration NOTIFY_INTERVAL = QueueReleaseTask.RELEASE_INTERVAL;

    private final ServerQueue queue;
    private final Scheduler scheduler = INSTANCE.getServer().getScheduler();

    /**
     * Starts the periodic queue-position notification task.
     */
    public void start() {
        scheduler.buildTask(INSTANCE, _ -> notifyQueuedPlayers())
                .repeat(NOTIFY_INTERVAL)
                .schedule();
    }

    private void notifyQueuedPlayers() {
        final List<QueuedPlayer> queuedPlayers = queue.getQueuedPlayers();

        for (int index = 0; index < queuedPlayers.size(); index++) {
            final QueuedPlayer queuedPlayer = queuedPlayers.get(index);
            final Player player = INSTANCE.getServer()
                    .getPlayer(queuedPlayer.playerId())
                    .orElse(null);

            if (player == null)
                continue;

            this.informPlayer(player, index + 1);
        }
    }

    /**
     * Updates the player's title and subtitle display with their current queue status.
     *
     * @param player   The player to notify.
     * @param position The player's position in the queue.
     */
    private void informPlayer(
            @NotNull Player player,
            int position
    ) {
        final int safePosition = Math.max(position, 1);

        final Component mainTitle = ColorUtils.color("<b><gradient:#CFF4FF:#86DBFF:#42C2FF>PlanetRealms</gradient></b>");
        final Component subtitle = MiniMessage.miniMessage().deserialize(
                "<gray>Position: <#E7BE67><bold>#<position></bold></#E7BE67>",
                Placeholder.parsed("position", String.valueOf(safePosition))
        );

        player.showTitle(Title.title(
                mainTitle,
                subtitle,
                Title.Times.times(
                        Duration.ZERO,
                        QueueReleaseTask.RELEASE_INTERVAL.minus(Duration.ofMillis(500)),
                        Duration.ZERO
                )
        ));
    }
}
