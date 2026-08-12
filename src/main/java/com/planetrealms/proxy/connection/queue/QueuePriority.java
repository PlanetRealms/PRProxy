package com.planetrealms.proxy.connection.queue;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum QueuePriority {
    BYPASS(-1),
    DEFAULT(0),
    VIP(100),
    STAFF(200);

    private final int weight;

    public boolean bypassesQueue() {
        return weight < 0;
    }
}