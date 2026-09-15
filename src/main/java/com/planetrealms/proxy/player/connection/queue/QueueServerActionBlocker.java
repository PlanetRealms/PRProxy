package com.planetrealms.proxy.player.connection.queue;

import com.planetrealms.protocol.annotation.PRListener;
import com.planetrealms.proxy.PRConfig;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.proxy.Player;

/**
 * Blocks commands from being executed while on the queue server, unless the player has admin perms
 */
@PRListener
public class QueueServerActionBlocker {

    @Subscribe(priority = 32_767)
    private void onCommand(CommandExecuteEvent event) {
        if (!(event.getCommandSource() instanceof Player player)) return;
        player.getCurrentServer()
                .filter(conn -> conn.getServerInfo().getName().equals(PRConfig.QUEUE_SERVER.get()))
                .ifPresent(_ -> {
                    // Allow admins to use commands in the queue server
                    if (player.hasPermission("pr.admin.queue.commands")) return;

                    // Block any command
                    event.setResult(CommandExecuteEvent.CommandResult.denied());
                });
    }
}
