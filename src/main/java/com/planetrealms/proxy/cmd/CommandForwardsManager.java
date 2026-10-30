package com.planetrealms.proxy.cmd;

import com.google.gson.reflect.TypeToken;
import com.planetrealms.commons.data.SavingDataMapManager;
import com.planetrealms.proxy.PRProxy;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.RawCommand;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Maps configurable command aliases to backend commands on the Velocity proxy.
 */
public final class CommandForwardsManager extends SavingDataMapManager<String, String> {
    private final PRProxy plugin;
    private final Map<String, CommandMeta> registeredAliases = new HashMap<>();
    private volatile Map<String, String> forwards = Map.of();

    public CommandForwardsManager(@NotNull PRProxy plugin) {
        super(
                plugin.getFileLoader(),
                plugin.getDataSavingManager(),
                plugin.getGson(),
                new File(plugin.getDataDir().toFile(), "command_forwards.json"),
                new TypeToken<Map<String, String>>() {}.getType(),
                false
        );
        this.plugin = plugin;
    }

    @Override
    public synchronized boolean loadAction(boolean createDefault) {
        try {
            if (!super.loadAction(createDefault)) return false;

            final Map<String, String> configured = new LinkedHashMap<>();
            this.getMap().forEach((key, value) -> {
                final String alias = key == null ? "" : key.trim().toLowerCase(Locale.ROOT);
                final String target = value == null ? "" : value.trim();
                if (!alias.matches("[a-z0-9_:-]+") || target.isBlank() || target.startsWith("/")) {
                    plugin.getLogger().warn("Ignoring invalid command forward: {} -> {}", key, value);
                    return;
                }
                configured.put(alias, target);
            });

            final CommandManager commands = plugin.getServer().getCommandManager();
            for (String oldAlias : new HashSet<>(registeredAliases.keySet())) {
                if (!configured.containsKey(oldAlias))
                    commands.unregister(registeredAliases.remove(oldAlias));
            }

            final Map<String, String> active = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : configured.entrySet()) {
                final String alias = entry.getKey();
                if (!registeredAliases.containsKey(alias)) {
                    if (commands.getCommandMeta(alias) != null) {
                        plugin.getLogger().warn("Cannot forward /{}: already registered by another proxy command", alias);
                        continue;
                    }

                    // Register aliases for command discovery; the event forwards their execution.
                    final CommandMeta meta = commands.metaBuilder(alias).plugin(plugin).build();
                    commands.register(meta, new RawCommand() {
                        @Override
                        public void execute(Invocation invocation) {
                            invocation.source().sendMessage(Component.text("This alias can only be used in game."));
                        }
                    });
                    registeredAliases.put(alias, meta);
                }
                active.put(alias, entry.getValue());
            }

            forwards = Map.copyOf(active);
            return true;
        } catch (RuntimeException e) {
            plugin.getLogger().error("Failed to reload command forwards", e);
            return false;
        }
    }

    @Override
    public synchronized void reload(boolean createDefault) {
        // SavingDataMapManager clears its map before reloading. Restore it if a
        // malformed JSON file cannot be loaded, keeping the prior aliases active.
        final Map<String, String> previous = this.getMap();
        this.clear();
        if (!this.loadAction(createDefault))
            this.set(previous);
    }

    @Subscribe
    public void onCommand(CommandExecuteEvent event) {
        if (!(event.getCommandSource() instanceof Player) || !event.getResult().isAllowed()) return;

        final String input = event.getCommand();
        final int separator = firstWhitespace(input);
        final String alias = (separator < 0 ? input : input.substring(0, separator)).toLowerCase(Locale.ROOT);
        final String target = forwards.get(alias);
        if (target == null) return;

        final String arguments = separator < 0 ? "" : input.substring(separator);
        event.setResult(CommandExecuteEvent.CommandResult.forwardToServer(target + arguments));
    }

    public synchronized void stop() {
        final CommandManager commands = plugin.getServer().getCommandManager();
        registeredAliases.values().forEach(commands::unregister);
        registeredAliases.clear();
        forwards = Map.of();
    }

    private static int firstWhitespace(String input) {
        for (int i = 0; i < input.length(); i++) {
            if (Character.isWhitespace(input.charAt(i))) return i;
        }
        return -1;
    }
}
