package gg.mylittleplanet.proxy.command;

import com.velocitypowered.api.command.CommandSource;
import dev.jorel.commandapi.VelocityExecutable;
import dev.jorel.commandapi.arguments.Argument;
import dev.jorel.commandapi.arguments.AbstractArgument;
import dev.jorel.commandapi.arguments.MultiLiteralArgument;
import dev.jorel.commandapi.executors.CommandArguments;
import gg.mylittleplanet.commons.utils.ColorUtils;
import gg.mylittleplanet.protocol.command.AbstractUsageCommandTree;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;

public class VelocityUsageCommandTree
        extends AbstractUsageCommandTree<VelocityUsageCommandTree, Argument<?>, CommandSource>
        implements VelocityExecutable<VelocityUsageCommandTree> {

    public static @NotNull String INCORRECT_USAGE_MSG = "<red>Incorrect command usage! Correct usage: <usage>";

    public VelocityUsageCommandTree(String commandName) {
        super(commandName);
    }

    @Override
    protected void executesWithHelp(BiFunction<CommandSource, CommandArguments, Integer> handler) {
        this.executes((sender, args) -> {
            handler.apply(sender, args);
        });
    }

    @Override
    protected void setArgumentHelpExecutor(Argument<?> argument, BiFunction<CommandSource, CommandArguments, Integer> handler) {
        argument.executes((sender, args) -> {
            handler.apply(sender, args);
        });
    }

    @Override
    protected void sendUsageMessage(CommandSource sender, String usageString) {
        sender.sendMessage(ColorUtils.color(
                INCORRECT_USAGE_MSG,
                Placeholder.parsed("usage", usageString)
        ));
    }

    @Override
    protected @Nullable String[] getMultiLiteralValues(AbstractArgument<?, ?, ?, ?> arg) {
        if (arg instanceof MultiLiteralArgument multi)
            return multi.getLiterals();
        return null;
    }

    @Override
    public VelocityUsageCommandTree instance() {
        return this;
    }
}