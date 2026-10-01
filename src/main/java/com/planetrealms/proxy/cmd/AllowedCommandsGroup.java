package com.planetrealms.proxy.cmd;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class AllowedCommandsGroup {
    private String permission;
    private boolean admin;
    private List<String> commands;

    public AllowedCommandsGroup(String permission, boolean admin, List<String> commands) {
        this.permission = permission;
        this.admin = admin;
        this.commands = commands;
    }
}
