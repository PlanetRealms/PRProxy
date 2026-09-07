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
     * Updates the player's action bar with their current queue status.
     *
     * @param player       The player to notify.
     * @param position     The player's position in the queue.
     */
    public static void update(
            @NotNull Player player,
            int position
    ) {
        final int safePosition = Math.max(position, 1);

        final Component message = MiniMessage.miniMessage().deserialize(
                "<yellow>Queue #<position>",
                Placeholder.parsed("position", String.valueOf(safePosition))
        );

        player.showTitle(Title.title(
                message,
                Component.empty(),
                Title.Times.times(
                        Duration.ZERO,
                        QueueReleaseTask.RELEASE_INTERVAL,
                        Duration.ZERO
                )
        ));
    }
}