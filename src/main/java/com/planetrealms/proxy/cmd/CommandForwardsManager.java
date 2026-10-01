package com.planetrealms.proxy.cmd;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.planetrealms.commons.data.DataSavingManager;
import com.planetrealms.commons.data.SavingDataMapManager;
import com.planetrealms.proxy.PRProxy;
import dev.jorel.commandapi.CommandAPI;
import dev.jorel.commandapi.CommandAPICommand;
import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class CommandForwardsManager extends SavingDataMapManager<String, String> {

    public CommandForwardsManager(@NotNull PRProxy plugin, @NotNull DataSavingManager dataSavingManager, @NotNull Gson gson) {
        super(
                plugin.getFileLoader(),
                dataSavingManager,
                gson,
                new File(plugin.getDataDir().toFile(), "command_forwards.json"),
                new TypeToken<Map<String, String>>() {
                }.getType(),
                false
        );
    }

    @Override
    public boolean loadAction(boolean createDefault) {
        final boolean load = super.loadAction(createDefault);
        if (load) {
            this.registerCommands();
        }
        return load;
    }

    private final Set<String> registeredCommandKeys = new HashSet<>();

    public void registerCommands() {
        if (this.getMap() == null) return;

        // Unregister previously registered forwards before re-registering
        for (String registeredKey : registeredCommandKeys) {
            CommandAPI.unregister(registeredKey);
        }
        registeredCommandKeys.clear();

        this.getMap().forEach((key, value) -> {
            new CommandAPICommand(key)
                    .executesPlayer((sender, args) -> {
                        if (sender instanceof Player player) {
                            player.spoofChatInput("/" + value);
                        }
                    })
                    .register();
            registeredCommandKeys.add(key);
        });
    }

    public String getForwardTarget(String command) {
        if (this.getMap() == null) return null;
        return this.getMap().get(command.toLowerCase());
    }

    public boolean isForwardTarget(String fullCommandLine) {
        if (this.getMap() == null) return false;
        String cleanCommand = fullCommandLine.trim();
        if (cleanCommand.startsWith("/")) {
            cleanCommand = cleanCommand.substring(1).trim();
        }
        cleanCommand = cleanCommand.toLowerCase();

        for (String target : this.getMap().values()) {
            String cleanTarget = target.trim().toLowerCase();
            if (cleanCommand.equalsIgnoreCase(cleanTarget) || cleanCommand.startsWith(cleanTarget + " ")) {
                return true;
            }
        }
        return false;
    }

    public String getAliasForTarget(String fullCommandLine) {
        if (this.getMap() == null) return null;
        String cleanCommand = fullCommandLine.trim();
        if (cleanCommand.startsWith("/")) {
            cleanCommand = cleanCommand.substring(1).trim();
        }
        cleanCommand = cleanCommand.toLowerCase();

        for (Map.Entry<String, String> entry : this.getMap().entrySet()) {
            String cleanTarget = entry.getValue().trim().toLowerCase();
            if (cleanCommand.equalsIgnoreCase(cleanTarget) || cleanCommand.startsWith(cleanTarget + " ")) {
                return entry.getKey().toLowerCase();
            }
        }
        return null;
    }
}
