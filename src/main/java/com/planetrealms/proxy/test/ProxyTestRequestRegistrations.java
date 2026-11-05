package com.planetrealms.proxy.test;

import com.planetrealms.event.impl.rabbitmq.RabbitMessage;
import com.planetrealms.event.impl.rabbitmq.RabbitMessageBus;
import com.planetrealms.proxy.test.listeners.GetPlayerServerTestHandler;
import com.planetrealms.proxy.test.listeners.GetRegisteredServersTestHandler;
import com.planetrealms.proxy.test.listeners.SendPlayerToServerTestHandler;
import com.planetrealms.testevents.proxy.request.GetPlayerServerRequest;
import com.planetrealms.testevents.proxy.request.GetRegisteredServersRequest;
import com.planetrealms.testevents.proxy.request.SendPlayerToServerRequest;
import lombok.experimental.UtilityClass;

/** Register shared test RPC requests on a bus separate from production traffic. */
@UtilityClass
public class ProxyTestRequestRegistrations {

    public static void registerAll(RabbitMessageBus<RabbitMessage> bus) {
        bus.registerRequestHandler(GetPlayerServerRequest.class, new GetPlayerServerTestHandler()::handle);
        bus.registerRequestHandler(GetRegisteredServersRequest.class, new GetRegisteredServersTestHandler()::handle);
        bus.registerRequestHandler(SendPlayerToServerRequest.class, new SendPlayerToServerTestHandler()::handle);
    }
}
