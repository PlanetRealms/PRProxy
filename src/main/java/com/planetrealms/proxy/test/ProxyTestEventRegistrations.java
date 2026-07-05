package com.planetrealms.proxy.test;

import com.planetrealms.event.impl.rabbitmq.RabbitEvent;
import com.planetrealms.event.registry.EventRegistry;
import com.planetrealms.proxy.test.listeners.GetPlayerServerTestListener;
import com.planetrealms.testevents.proxy.GetPlayerServerEvent;
import org.jetbrains.annotations.NotNull;

public final class ProxyTestEventRegistrations {
    private ProxyTestEventRegistrations() {}

    // FIXME annotation based and reflcetion!
    public static void registerAll(@NotNull EventRegistry<RabbitEvent> registry) {
        registry.subscribe(GetPlayerServerEvent.class, new GetPlayerServerTestListener());
    }
}