package com.planetrealms.proxy.connection;

import com.velocitypowered.api.proxy.Player;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

public class QueueStatusRenderer {

    public void update(
            @NotNull Player player,
            @NotNull QueuedPlayer queuedPlayer,
            int position,
            @NotNull QueueStatus status
    ) {
        String destination = formatType(queuedPlayer.targetType());
        String statusText = formatStatus(status);

        Component title = Component.text("Waiting in queue", NamedTextColor.GOLD);
        Component subtitle = Component.text(
                "Position " + Math.max(position, 1)
                        + " • " + destination
                        + " • " + statusText,
                NamedTextColor.YELLOW
        );

        player.showTitle(Title.title(
                title,
                subtitle,
                Title.Times.times(
                        Duration.ofMillis(250),
                        Duration.ofSeconds(3),
                        Duration.ofMillis(750)
                )
        ));
        player.sendActionBar(subtitle);

        DEBUG_LOGGER.info(DebugSourceImpl.QUEUE,
                "Updated queue status for " + player.getUniqueId()
                        + ": position=" + position
                        + ", destination=" + destination
                        + ", status=" + status);
    }

    public void showConnecting(
            @NotNull Player player,
            @NotNull ProtocolServerType targetType
    ) {
        Component title = Component.text("Connecting", NamedTextColor.GREEN);
        Component subtitle = Component.text(
                "Sending you to " + formatType(targetType) + "...",
                NamedTextColor.YELLOW
        );
        player.showTitle(Title.title(title, subtitle));
        player.sendActionBar(subtitle);
    }

    public void showEnteredLimbo(@NotNull Player player) {
        Component title = Component.text("Please wait", NamedTextColor.GOLD);
        Component subtitle = Component.text(
                "You are waiting for a server to become available.",
                NamedTextColor.YELLOW
        );
        player.showTitle(Title.title(title, subtitle));
        player.sendActionBar(subtitle);
    }

    public void clear(@NotNull Player player) {
        player.clearTitle();
        player.sendActionBar(Component.empty());
    }

    private String formatType(@NotNull ProtocolServerType type) {
        return switch (type) {
            case LOBBY -> "Lobby";
            case NETHER -> "Nether";
            case PLANETS -> "Planets";
            case LIMBO -> "Limbo";
            case PROXY -> "Proxy";
        };
    }

    private String formatStatus(@NotNull QueueStatus status) {
        return switch (status) {
            case WAITING_FOR_CAPACITY -> "Waiting for capacity";
            case SERVER_OFFLINE -> "Servers are offline";
            case SERVER_RECOVERING -> "Servers are recovering";
            case CONNECTING -> "Connecting now";
            case PLANET_LOADING -> "Loading your planet";
        };
    }
}