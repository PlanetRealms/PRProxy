package com.planetrealms.proxy.balancing.impl.social;

import com.planetrealms.protocol.DebugSourceImpl;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;

public class SocialServerStateManager {

    private final Map<String, SocialServerState> states = new ConcurrentHashMap<>();

    @Unmodifiable
    public @NotNull Map<@NotNull String, SocialServerState> getStates() {
        return Collections.unmodifiableMap(states);
    }

    public void register(@NotNull String serverId) {
        states.putIfAbsent(serverId, SocialServerState.RESERVE);
    }

    public void remove(@NotNull String serverId) {
        if (states.remove(serverId) != null) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "Removed social server " + serverId
            );
        }
    }

    public @NotNull SocialServerState get(@NotNull String serverId) {
        return states.getOrDefault(serverId, SocialServerState.RESERVE);
    }

    public void set(
            @NotNull String serverId,
            @NotNull SocialServerState state
    ) {
        SocialServerState old = states.put(serverId, state);
        if (old != state) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "Changed social server " + serverId
                            + " from " + old + " to " + state
            );
        }
    }

    public boolean hasState(
            @NotNull String serverId,
            @NotNull SocialServerState state
    ) {
        return get(serverId) == state;
    }

    public @NotNull Set<String> getInState(@NotNull SocialServerState state) {
        Set<String> result = new HashSet<>();
        states.forEach((serverId, current) -> {
            if (current == state) result.add(serverId);
        });
        return result;
    }
}