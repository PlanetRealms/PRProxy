package com.planetrealms.proxy.cmd;

import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.planetrealms.proxy.PRProxy;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.RawCommand;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Rewrites configured command aliases before Velocity executes a proxy command or
 * forwards an unknown command to the connected backend.
 */
public final class CommandForwardsManager {
    private static final Type FORWARDS_TYPE = new TypeToken<Map<String, String>>() {}.getType();

    private final PRProxy plugin;
    private final Path configPath;
    private final Map<String, CommandMeta> registeredAliases = new HashMap<>();
    private volatile Map<String, String> forwards = Map.of();

    public CommandForwardsManager(@NotNull PRProxy plugin) {
        this.plugin = plugin;
        this.configPath = plugin.getDataDir().resolve("command_forwards.json");
    }

    public synchronized void reload() {
        final Map<String, String> loaded;
        try {
            Files.createDirectories(configPath.getParent());
            if (Files.notExists(configPath)) {
                try (InputStream resource = plugin.getClass().getResourceAsStream("/command_forwards.json")) {
                    if (resource == null)
                        throw new IOException("Missing bundled command_forwards.json");
                    Files.copy(resource, configPath);
                }
            }

            try (Reader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
                loaded = plugin.getGson().fromJson(reader, FORWARDS_TYPE);
            }
        } catch (IOException | JsonParseException e) {
            plugin.getLogger().error("Failed to load command forwards from {}", configPath, e);
            return; // Keep the previous mappings if the file is invalid.
        }

        final Map<String, String> configured = new LinkedHashMap<>();
        if (loaded != null) {
            for (Map.Entry<String, String> entry : loaded.entrySet()) {
                final String alias = entry.getKey() == null ? "" : entry.getKey().trim().toLowerCase(Locale.ROOT);
                final String target = entry.getValue() == null ? "" : entry.getValue().trim();

                if (!alias.matches("[a-z0-9_:-]+") || target.isBlank() || target.startsWith("/")) {
                    plugin.getLogger().warn("Ignoring invalid command forward: {} -> {}", entry.getKey(), entry.getValue());
                    continue;
                }
                configured.put(alias, target);
            }
        }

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

                // Expose aliases in the client's command tree. The player invocation
                // is intercepted by onCommand and forwarded, never executed here.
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
    }

    @Subscribe
    public void onCommand(CommandExecuteEvent event) {
        if (!(event.getCommandSource() instanceof Player) || !event.getResult().isAllowed()) return;

        final String input = event.getCommand();
        final int separator = firstWhitespace(input);
        final String alias = (separator < 0 ? input : input.substring(0, separator)).toLowerCase(Locale.ROOT);
        final String target = forwards.get(alias);
        if (target == null) return;

        // Preserve any additional arguments (including whitespace) instead of
        // dispatching a second command from the player.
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
