package com.planetrealms.proxy.connection.queue;

import com.velocitypowered.api.proxy.Player;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.jetbrains.annotations.NotNull;

/**
 * Utility class for notifying players about their queue status.
 */
@UtilityClass
public class QueueStatusNotifier {

    /**
     * Updates the player's action bar with their current queue status.
     *
     * @param player       The player to notify.
     * @param queuedPlayer The queued player information.
     * @param position     The player's position in the queue.
     * @param status       The current status of the queue for the player.
     */
    public static void update(
            @NotNull Player player,
            @NotNull QueuedPlayer queuedPlayer,
            int position
    ) {
        final int safePosition = Math.max(position, 1);
        final String destination = queuedPlayer.targetType().name().toLowerCase();

        final Component message = MiniMessage.miniMessage().deserialize(
                "<yellow>Queue #<position> • <destination>",
                Placeholder.parsed("position", String.valueOf(safePosition)),
                Placeholder.parsed("destination", destination)
        );

        player.sendActionBar(message);
    }
}