package com.planetrealms.proxy.cmd;

import com.google.common.reflect.TypeToken;
import com.planetrealms.commons.data.SavingDataMapManager;
import com.planetrealms.proxy.PRProxy;
import dev.jorel.commandapi.CommandAPICommand;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.Map;

public class CommandForwardsManager extends SavingDataMapManager<String, String> {

    public CommandForwardsManager(@NotNull PRProxy plugin) {
        super(
                plugin.getFileLoader(),
                plugin.getDataSavingManager(),
                plugin.getGson(),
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
            this.getMap().forEach((key, value) ->
                    new CommandAPICommand(key)
                            .executesPlayer((sender, args) -> {
                                sender.spoofChatInput("/" + value);
                            })
                            .register()
            );
        }
        return load;
    }
}
