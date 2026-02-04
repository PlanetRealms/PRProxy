package gg.mylittleplanet.proxy.cmd.arg;

import dev.jorel.commandapi.arguments.ArgumentSuggestions;
import dev.jorel.commandapi.arguments.StringArgument;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public final class EnumArgument {

    private EnumArgument() {}

    @SafeVarargs
    public static <E extends Enum<E>> StringArgument of(@NotNull Class<E> enumClass, @NotNull E... filterOut) {
        final Set<E> filtered = Set.of(filterOut);
        final StringArgument arg = new StringArgument(uncapitalize(enumClass.getSimpleName()));
        
        arg.replaceSuggestions(ArgumentSuggestions.stringCollectionAsync(info ->
                CompletableFuture.completedFuture(
                        Arrays.stream(enumClass.getEnumConstants())
                                .filter(e -> !filtered.contains(e))
                                .map(Enum::name)
                                .map(String::toLowerCase)
                                .toList()
                )
        ));
        
        return arg;
    }

    @SafeVarargs
    public static <E extends Enum<E>> @Nullable E parse(
            @NotNull Class<E> enumClass,
            @Nullable String input,
            @NotNull E... filterOut
    ) {
        if (input == null) return null;
        try {
            E value = Enum.valueOf(enumClass, input.toUpperCase());
            if (Set.of(filterOut).contains(value)) return null;
            return value;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String uncapitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return Character.toLowerCase(str.charAt(0)) + str.substring(1);
    }
}