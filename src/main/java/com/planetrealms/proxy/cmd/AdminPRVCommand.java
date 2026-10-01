package com.planetrealms.proxy.cmd;

import com.planetrealms.proxy.PRMessages;
import dev.jorel.commandapi.arguments.LiteralArgument;
import com.planetrealms.commons.logger.DebugLevel;
import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.protocol.annotation.PRCommand;
import com.planetrealms.proxy.cmd.arg.EnumArgument;
import com.planetrealms.proxy.config.ConfigPropertyClass;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRCommand
public class AdminPRVCommand extends VelocityUsageCommandTree {

    public AdminPRVCommand() {
        super("adminprv");


        this.withPermission("pr.admin.command.adminpr")
                .then(new LiteralArgument("reload")
                        .executes((sender, args) -> {
                            DEBUG_LOGGER.setUnexpectedErrorMessage(PRMessages.UNEXPECTED_ERROR.get());
                            INSTANCE.getRegisteredConfigs().values().forEach(ConfigPropertyClass::reload);
                            if (INSTANCE.getCommandForwardsManager() != null) {
                                INSTANCE.getCommandForwardsManager().loadAction(false);
                            }
                            if (INSTANCE.getAllowedCommandsManager() != null) {
                                INSTANCE.getAllowedCommandsManager().loadAction(false);
                            }
                            sender.sendMessage(ColorUtils.color("<green>Configuration files reloaded successfully."));
                        })
                )
                .then(new LiteralArgument("info")
                        .executes((sender, args) -> {

                        })
                )
                .thenNestedWithUsage(
                        new LiteralArgument("debuglevel"),
                        EnumArgument.of(DebugLevel.class)
                                .executes((sender, args) -> {
                                            final DebugLevel level = EnumArgument.parse(DebugLevel.class, args.getUnchecked(0));
                                            assert level != null;

                                            DEBUG_LOGGER.resetSourceLevels();
                                            DEBUG_LOGGER.setMinLevel(level);

                                            sender.sendMessage(ColorUtils.color(
                                                    "<green>Set global debug level to <yellow><level>",
                                                    Placeholder.parsed("level", level.name())
                                            ));
                                        }
                                )
                )
                .thenNestedWithUsage(
                        new LiteralArgument("debug"),
                        EnumArgument.of(DebugSourceImpl.class),
                        EnumArgument.of(DebugLevel.class)
                                .executes((sender, args) -> {
                                            final DebugSourceImpl source = EnumArgument.parse(DebugSourceImpl.class, args.getUnchecked(0));
                                            final DebugLevel level = EnumArgument.parse(DebugLevel.class, args.getUnchecked(1));
                                            assert source != null && level != null;

                                            DEBUG_LOGGER.setSourceLevel(source, level);

                                            sender.sendMessage(ColorUtils.color(
                                                    "<green>Set debug level of <yellow><source> to <yellow><level>",
                                                    Placeholder.parsed("source", source.name()),
                                                    Placeholder.parsed("level", level.name())
                                            ));
                                        }
                                )
                );
    }
}
