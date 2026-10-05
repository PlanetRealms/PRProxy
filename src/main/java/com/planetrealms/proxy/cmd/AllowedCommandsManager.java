package com.planetrealms.proxy.cmd;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.planetrealms.commons.data.DataSavingManager;
import com.planetrealms.commons.data.SavingDataListManager;
import com.planetrealms.proxy.PRProxy;
import com.velocitypowered.api.permission.PermissionSubject;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.*;

public class AllowedCommandsManager extends SavingDataListManager<AllowedCommandsGroup> {

    private final CommandForwardsManager forwardsManager;

    public AllowedCommandsManager(@NotNull final PRProxy plugin, @NotNull final DataSavingManager dataSavingManager, @NotNull final Gson gson, @NotNull final CommandForwardsManager forwardsManager) {
        super(
                plugin.getFileLoader(),
                dataSavingManager,
                gson,
                new File(plugin.getDataDir().toFile(), "allowed_commands.json"),
                new TypeToken<List<AllowedCommandsGroup>>() {
                }.getType(),
                false
        );
        this.forwardsManager = forwardsManager;
    }

    @Override
    public boolean loadAction(final boolean createDefault) {
        final boolean load = super.loadAction(createDefault);
        if (load && this.getList() != null) {
            for (final AllowedCommandsGroup group : this.getList()) {
                if (group.isAdmin() && group.getCommands() != null && !group.getCommands().isEmpty())
                    PRProxy.DEBUG_LOGGER.warn(
                            "AllowedCommandsGroup with permission '" + group.getPermission()
                                    + "' has admin set to true, but also has commands defined. Admin groups should not have commands specified!"
                    );
            }
        }
        return load;
    }

    /**
     * Checks whether a command (or command line) is allowed for a permission subject (player).
     *
     * @param subject The permission subject (e.g. Velocity Player)
     * @param fullCommandLine The command line or command name (e.g., "skills" or "planet skills")
     * @return true if the command is allowed, false otherwise.
     */
    public boolean isCommandAllowed(@NotNull final PermissionSubject subject, @NotNull final String fullCommandLine) {
        if (this.getList() == null || this.getList().isEmpty())
            return true;

        // Clean up command string: remove leading slash if present and get root command / arguments
        String cleanCommand = fullCommandLine.trim();
        if (cleanCommand.startsWith("/"))
            cleanCommand = cleanCommand.substring(1).trim();

        if (cleanCommand.isEmpty())
            return true;

        final String[] parts = cleanCommand.split("\\s+");
        final String rootCommand = parts[0].toLowerCase();

        // If the command is a forwarded alias (e.g., "skills" -> "planet skills"), check target command too
        final String forwardTarget = forwardsManager != null ? forwardsManager.getForwardTarget(rootCommand) : null;
        final String forwardRoot = forwardTarget != null ? forwardTarget.split("\\s+")[0].toLowerCase() : null;
        final String aliasForTarget = forwardsManager != null ? forwardsManager.getAliasForTarget(cleanCommand) : null;

        boolean hasAnyAdminGroup = false;
        final Set<String> allowedCommands = new HashSet<>();

        for (final AllowedCommandsGroup group : this.getList()) {
            if (group.getPermission() != null && subject.hasPermission(group.getPermission())) {
                if (group.isAdmin()) {
                    hasAnyAdminGroup = true;
                    break;
                }
                if (group.getCommands() != null) {
                    for (final String cmd : group.getCommands())
                        allowedCommands.add(cmd.toLowerCase());
                }
            }
        }

        if (hasAnyAdminGroup)
            return true;

        if (allowedCommands.contains(rootCommand))
            return true;

        if (forwardRoot != null && allowedCommands.contains(forwardRoot))
            return true;

        if (aliasForTarget != null && allowedCommands.contains(aliasForTarget))
            return true;

        return false;
    }
}
