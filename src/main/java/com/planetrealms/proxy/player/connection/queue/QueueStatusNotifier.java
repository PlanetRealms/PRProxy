package com.planetrealms.proxy.player.connection.queue;

import com.velocitypowered.api.proxy.Player;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

/**
 * Utility class for notifying players about their queue status.
 */
@UtilityClass
public class QueueStatusNotifier {

    /**
     * Updates the player's title and subtitle display with their current queue status.
     *
     * @param player       The player to notify.
     * @param position     The player's position in the queue.
     */
    public static void update(
            @NotNull Player player,
            int position
    ) {
        final int safePosition = Math.max(position, 1);

        final Component mainTitle = Component.text("\uEFF3");
        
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
