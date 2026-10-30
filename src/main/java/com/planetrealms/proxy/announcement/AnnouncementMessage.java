package com.planetrealms.proxy.announcement;

import com.planetrealms.protocol.sound.PRSound;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

public record AnnouncementMessage(@Nullable Component message, @Nullable PRSound sound) {
}