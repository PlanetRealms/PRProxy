package com.planetrealms.proxy.test;
import com.planetrealms.event.impl.rabbitmq.RabbitEvent;
import com.planetrealms.event.registry.EventRegistry;
import com.planetrealms.proxy.test.listeners.*;
import com.planetrealms.testevents.proxy.impl.*;
import org.jetbrains.annotations.NotNull;
public final class ProxyTestEventRegistrations {
    private ProxyTestEventRegistrations() {}
    public static void registerAll(@NotNull EventRegistry<RabbitEvent> registry) {
        registry.subscribe(GetPlayerServerEvent.class, new GetPlayerServerTestListener());
        registry.subscribe(GetRegisteredServersEvent.class, new GetRegisteredServersTestListener());
        registry.subscribe(SendPlayerToServerEvent.class, new SendPlayerToServerTestListener());
        registry.subscribe(GetServerSnapshotsEvent.class, new GetServerSnapshotsTestListener());
        registry.subscribe(GetPlayerQueueStateEvent.class, new GetPlayerQueueStateTestListener());
    }
}
