package com.planetrealms.proxy.player.connection.queue.priority;

import com.planetrealms.proxy.player.PRProxyPlayer;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.NodeType;
import org.jetbrains.annotations.NotNull;

/**
 * A default implementation of the {@link QueuePriorityResolver} interface that resolves queue priority based on
 * LuckPerms permissions. Players with permissions in the format "pr.queue.priority.X" will have their queue priority
 * set to the highest value of X they possess. If a player has no such permissions, their priority will be 0.
 */
public class PermissionQueuePriorityResolver implements QueuePriorityResolver {
    private final static String PERMISSION_PREFIX = "pr.queue.priority.";

    @Override
    public int resolve(@NotNull PRProxyPlayer player) {
        final User user = LuckPermsProvider.get().getUserManager().getUser(player.getPlayerId());
        if (user == null) return 0;

        return user.getNodes(NodeType.PERMISSION).stream()
                .filter(node -> node.getKey().startsWith(PERMISSION_PREFIX))
                .mapToInt(node -> {
                    final String value = node.getKey().substring(PERMISSION_PREFIX.length());
                    try {
                        return Integer.parseInt(value);
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);
    }
}