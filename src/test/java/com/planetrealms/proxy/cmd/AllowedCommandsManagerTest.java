package com.planetrealms.proxy.cmd;

import com.velocitypowered.api.permission.PermissionSubject;
import com.velocitypowered.api.permission.Tristate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class AllowedCommandsManagerTest {

    private AllowedCommandsManager allowedCommandsManager;
    private CommandForwardsManager forwardsManager;
    private PermissionSubject subject;

    @BeforeEach
    void setUp() {
        forwardsManager = Mockito.mock(CommandForwardsManager.class);
        allowedCommandsManager = Mockito.mock(AllowedCommandsManager.class, Mockito.CALLS_REAL_METHODS);
        subject = Mockito.mock(PermissionSubject.class);

        when(forwardsManager.getForwardTarget("skills")).thenReturn("planet skills");
        when(forwardsManager.getForwardTarget("go")).thenReturn("planet go");
        when(forwardsManager.getAliasForTarget("planet skills")).thenReturn("skills");
        when(forwardsManager.getAliasForTarget("planet go")).thenReturn("go");
    }

    @Test
    void testAdminPermissionAllowsAllCommands() {
        AllowedCommandsGroup adminGroup = new AllowedCommandsGroup("pr.commands.admin", true, null);
        AllowedCommandsGroup defaultGroup = new AllowedCommandsGroup("pr.commands.default", false, List.of("skills"));

        when(allowedCommandsManager.getList()).thenReturn(List.of(adminGroup, defaultGroup));
        when(subject.hasPermission("pr.commands.admin")).thenReturn(true);

        assertTrue(allowedCommandsManager.isCommandAllowed(subject, "anycommand"));
        assertTrue(allowedCommandsManager.isCommandAllowed(subject, "/ban player"));
    }

    @Test
    void testGroupPermissionAllowsSpecifiedAndForwardedCommands() {
        AllowedCommandsGroup defaultGroup = new AllowedCommandsGroup("pr.commands.default", false, List.of("planet", "go"));

        when(allowedCommandsManager.getList()).thenReturn(List.of(defaultGroup));
        when(subject.hasPermission("pr.commands.default")).thenReturn(true);

        // "planet" is explicitly in allowed commands
        assertTrue(allowedCommandsManager.isCommandAllowed(subject, "planet"));
        assertTrue(allowedCommandsManager.isCommandAllowed(subject, "/planet go"));

        // "go" forwards to "planet go", root "go" is allowed
        assertTrue(allowedCommandsManager.isCommandAllowed(subject, "go"));

        // "skills" forwards to "planet skills", and "planet" is allowed, so "skills" is allowed via forward target root
        assertTrue(allowedCommandsManager.isCommandAllowed(subject, "skills"));

        // "kick" is not allowed
        assertFalse(allowedCommandsManager.isCommandAllowed(subject, "kick"));
    }

    @Test
    void testSpoofedTargetCommandAllowedWhenAliasInGroup() {
        // Group has "skills" alias, but NOT "planet"
        AllowedCommandsGroup defaultGroup = new AllowedCommandsGroup("pr.commands.default", false, List.of("skills"));

        when(allowedCommandsManager.getList()).thenReturn(List.of(defaultGroup));
        when(subject.hasPermission("pr.commands.default")).thenReturn(true);

        // Alias "skills" is in group
        assertTrue(allowedCommandsManager.isCommandAllowed(subject, "skills"));

        // Spoofed command "planet skills" should also be allowed because "skills" maps to "planet skills"
        assertTrue(allowedCommandsManager.isCommandAllowed(subject, "planet skills"));

        // Direct "planet" without alias should be disallowed
        assertFalse(allowedCommandsManager.isCommandAllowed(subject, "planet"));
    }

    @Test
    void testMultipleGroupsInheritance() {
        AllowedCommandsGroup defaultGroup = new AllowedCommandsGroup("pr.commands.default", false, List.of("skills"));
        AllowedCommandsGroup vipGroup = new AllowedCommandsGroup("pr.commands.vip", false, List.of("bank", "bin"));

        when(allowedCommandsManager.getList()).thenReturn(List.of(defaultGroup, vipGroup));
        when(subject.hasPermission("pr.commands.default")).thenReturn(true);
        when(subject.hasPermission("pr.commands.vip")).thenReturn(true);

        assertTrue(allowedCommandsManager.isCommandAllowed(subject, "skills"));
        assertTrue(allowedCommandsManager.isCommandAllowed(subject, "bank"));
        assertTrue(allowedCommandsManager.isCommandAllowed(subject, "bin"));
        assertFalse(allowedCommandsManager.isCommandAllowed(subject, "upgrades"));
    }
}
