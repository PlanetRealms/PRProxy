package com.planetrealms.proxy.balancing.impl.social;

import com.planetrealms.protocol.DebugSourceImpl;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

public class SocialServerStateManager {
    private final Map<String, SocialServerActivityState> states = new ConcurrentHashMap<>();

    public void register(@NotNull String serverId) {
        states.putIfAbsent(serverId, SocialServerActivityState.RESERVE);
    }

    public void remove(@NotNull String serverId) {
        if (states.remove(serverId) != null) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "Removed social server " + serverId
            );
        }
    }

    public @NotNull SocialServerActivityState get(@NotNull String serverId) {
        return states.getOrDefault(serverId, SocialServerActivityState.RESERVE);
    }

    public void set(
            @NotNull String serverId,
            @NotNull SocialServerActivityState state
    ) {
        final SocialServerActivityState old = states.put(serverId, state);
        if (old != state) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "Changed social server " + serverId
                            + "state  from " + old + " to " + state
            );
        }
    }
}