package com.planetrealms.proxy.cmd;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AllowedCommandsGroup {
    private @NotNull String permission;
    private boolean admin;
    private @NotNull List<@NotNull String> commands;
}
