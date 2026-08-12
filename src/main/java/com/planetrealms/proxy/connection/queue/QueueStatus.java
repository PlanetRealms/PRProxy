package com.planetrealms.proxy.connection.queue;

public enum QueueStatus {
    WAITING_FOR_CAPACITY,
    SERVER_OFFLINE,
    SERVER_RECOVERING,
    CONNECTING,
    PLANET_LOADING
}