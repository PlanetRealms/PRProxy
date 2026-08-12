package com.planetrealms.proxy.test;

import com.planetrealms.event.impl.rabbitmq.RabbitEvent;
import com.planetrealms.event.registry.EventRegistry;
import com.planetrealms.proxy.test.listeners.GetPlayerQueueStatusTestListener;
import com.planetrealms.proxy.test.listeners.GetPlayerServerTestListener;
import com.planetrealms.proxy.test.listeners.GetRegisteredServersTestListener;
import com.planetrealms.proxy.test.listeners.SendPlayerToServerTestListener;
import com.planetrealms.testevents.proxy.impl.GetPlayerQueueStatusEvent;
import com.planetrealms.testevents.proxy.impl.GetPlayerServerEvent;
import com.planetrealms.testevents.proxy.impl.GetRegisteredServersEvent;
import com.planetrealms.testevents.proxy.impl.SendPlayerToServerEvent;
import org.jetbrains.annotations.NotNull;

public final class ProxyTestEventRegistrations {
    private ProxyTestEventRegistrations() {}

    // FIXME annotation based and reflcetion!
    public static void registerAll(@NotNull EventRegistry<RabbitEvent> registry) {
        registry.subscribe(GetPlayerServerEvent.class, new GetPlayerServerTestListener());
        registry.subscribe(GetPlayerQueueStatusEvent.class, new GetPlayerQueueStatusTestListener());
        registry.subscribe(GetRegisteredServersEvent.class, new GetRegisteredServersTestListener());
        registry.subscribe(SendPlayerToServerEvent.class, new SendPlayerToServerTestListener());

    }
}