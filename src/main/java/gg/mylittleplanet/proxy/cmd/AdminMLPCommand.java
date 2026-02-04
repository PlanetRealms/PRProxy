package gg.mylittleplanet.proxy.cmd;

import dev.jorel.commandapi.arguments.LiteralArgument;
import gg.mylittleplanet.commons.logger.DebugLevel;
import gg.mylittleplanet.commons.utils.ColorUtils;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.proxy.MLPMessages;
import gg.mylittleplanet.proxy.annotation.MLPCommand;
import gg.mylittleplanet.proxy.cmd.arg.EnumArgument;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;

@MLPCommand
public class AdminMLPCommand extends VelocityUsageCommandTree {

    public AdminMLPCommand() {
        super("adminmlpv");

        final MLPMessages mlpMessages = new MLPMessages();

        this.withPermission("mlp.admin.command.adminmlp")
                .then(new LiteralArgument("reload")
                        .executes((sender, args) -> {
                            mlpMessages.reload();
                            sender.sendMessage(ColorUtils.color(MLPMessages.COMMAND_INCORRECT_USAGE.get()));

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
