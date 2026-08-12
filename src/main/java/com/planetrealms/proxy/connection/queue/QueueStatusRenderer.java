package com.planetrealms.proxy.connection.queue;

import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.NotNull;

import java.util.OptionalLong;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

public class QueueStatusRenderer {

    private static final String[] ANIMATION = {
            "⠋",
            "⠙",
            "⠹",
            "⠸",
            "⠼",
            "⠴",
            "⠦",
            "⠧",
            "⠇",
            "⠏"
    };

    public void update(
            @NotNull Player player,
            @NotNull QueuedPlayer queuedPlayer,
            int position,
            @NotNull QueueStatus status,
            @NotNull QueueReleaseActivityTracker activity
    ) {
        int safePosition = Math.max(position, 1);
        String animation = currentAnimation();

        String destination =
                formatType(queuedPlayer.targetType());

        String statusText =
                formatStatus(status);

        OptionalLong estimate =
                activity.estimateSeconds(safePosition - 1);

        String eta = estimate.isPresent()
                ? " ~" + formatDuration(estimate.getAsLong())
                : "";

        Component message = Component.text(
                animation
                        + "  Queue #"
                        + safePosition
                        + " • "
                        + destination
                        + " • "
                        + statusText
                        + eta,
                NamedTextColor.YELLOW
        );

        player.sendActionBar(message);

        DEBUG_LOGGER.info(
                DebugSourceImpl.QUEUE,
                "Updated action-bar queue status for "
                        + player.getUniqueId()
                        + ": position="
                        + safePosition
                        + ", destination="
                        + destination
                        + ", status="
                        + status
                        + ", eta="
                        + (estimate.isPresent()
                        ? estimate.getAsLong() + "s"
                        : "unknown")
        );
    }

    public void showEnteredLimbo(@NotNull Player player) {
        player.sendActionBar(
                Component.text(
                        "⏳ Waiting for an available server...",
                        NamedTextColor.YELLOW
                )
        );
    }

    public void showConnecting(
            @NotNull Player player,
            @NotNull ProtocolServerType targetType
    ) {
        player.sendActionBar(
                Component.text(
                        "➜ Connecting to "
                                + formatType(targetType)
                                + "...",
                        NamedTextColor.GREEN
                )
        );
    }

    public void clear(@NotNull Player player) {
        player.clearTitle();
        player.sendActionBar(Component.empty());
    }

    private String currentAnimation() {
        long frame = System.currentTimeMillis() / 350L;
        return ANIMATION[(int) (frame % ANIMATION.length)];
    }

    private String formatDuration(long seconds) {
        if (seconds < 60) {
            return seconds + "s";
        }

        long minutes = seconds / 60;
        long remainingSeconds = seconds % 60;

        if (remainingSeconds == 0) {
            return minutes + "m";
        }

        return minutes + "m " + remainingSeconds + "s";
    }

    private String formatType(
            @NotNull ProtocolServerType type
    ) {
        return switch (type) {
            case LOBBY -> "Lobby";
            case NETHER -> "Nether";
            case PLANETS -> "Planets";
            case LIMBO -> "Limbo";
            case PROXY -> "Proxy";
        };
    }

    private String formatStatus(
            @NotNull QueueStatus status
    ) {
        return switch (status) {
            case WAITING_FOR_CAPACITY -> "waiting";
            case SERVER_OFFLINE -> "offline";
            case SERVER_RECOVERING -> "recovering";
            case CONNECTING -> "connecting";
            case PLANET_LOADING -> "loading";
        };
    }
}