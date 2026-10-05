package com.planetrealms.proxy.player.listener;

import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.event.annotation.PRListener;
import com.planetrealms.proxy.PRMessages;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.cmd.AllowedCommandsManager;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.event.player.TabCompleteEvent;
import com.velocitypowered.api.proxy.Player;

import java.util.ArrayList;
import java.util.List;

@PRListener
public class PlayerCommandListener {

    @Subscribe
    public void onCommandExecute(final CommandExecuteEvent event) {
        if (!(event.getCommandSource() instanceof final Player player))
            return;

        final AllowedCommandsManager manager = PRProxy.INSTANCE.getAllowedCommandsManager();
        if (manager == null)
            return;

        final String commandLine = event.getCommand();
        if (!manager.isCommandAllowed(player, commandLine)) {
            event.setResult(CommandExecuteEvent.CommandResult.denied());
            final String message = PRMessages.COMMAND_NOT_ALLOWED.get();
            if (message != null && !message.isEmpty())
                player.sendMessage(ColorUtils.color(message));
        }
    }

    @Subscribe
    public void onTabComplete(final TabCompleteEvent event) {
        if (!(event.getCommandSource() instanceof final Player player))
            return;

        final AllowedCommandsManager manager = PRProxy.INSTANCE.getAllowedCommandsManager();
        if (manager == null)
            return;

        String rawBuffer = event.getPartialMessage();
        if (rawBuffer.startsWith("/"))
            rawBuffer = rawBuffer.substring(1);

        // If typing the root command (e.g. rawBuffer has no space or space is at the end of first word)
        final String[] parts = rawBuffer.split("\\s+", 2);
        final String currentRoot = parts[0];

        // Filter tab completion suggestions if player is attempting a root command
        final List<String> suggestions = new ArrayList<>(event.getSuggestions());
        if (!suggestions.isEmpty() && !rawBuffer.contains(" ")) {
            suggestions.removeIf(suggestion -> {
                final String cmdCandidate = suggestion.startsWith("/") ? suggestion.substring(1) : suggestion;
                return !manager.isCommandAllowed(player, cmdCandidate);
            });
            event.getSuggestions().clear();
            event.getSuggestions().addAll(suggestions);
        } else if (rawBuffer.contains(" ") && !manager.isCommandAllowed(player, currentRoot)) {
            // If typing arguments for a disallowed command, clear suggestions
            event.getSuggestions().clear();
        }
    }
}
