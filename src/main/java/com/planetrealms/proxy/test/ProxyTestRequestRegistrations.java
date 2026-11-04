package com.planetrealms.proxy.test;

import com.google.gson.Gson;
import com.planetrealms.event.impl.rabbitmq.RabbitMessage;
import com.planetrealms.event.impl.rabbitmq.RabbitMessageBus;
import com.planetrealms.proxy.test.listeners.GetPlayerServerTestHandler;
import com.planetrealms.proxy.test.listeners.GetRegisteredServersTestHandler;
import com.planetrealms.proxy.test.listeners.SendPlayerToServerTestHandler;
import com.planetrealms.proxy.test.requests.GetPlayerServerTestRequest;
import com.planetrealms.proxy.test.requests.GetRegisteredServersTestRequest;
import com.planetrealms.proxy.test.requests.SendPlayerToServerTestRequest;
import lombok.experimental.UtilityClass;

/** Test RPC requests are isolated from the production PRCommunication hierarchy. */
@UtilityClass
public class ProxyTestRequestRegistrations {

    public static void registerAll(RabbitMessageBus<RabbitMessage> bus, Gson gson) {
        // Keep PRTestEvents message IDs as the wire contract while its repository
        // is migrated separately to the new PREvents RPCRequest interface.
        bus.registerDeserializer(GetPlayerServerTestRequest.WIRE_TYPE,
                json -> gson.fromJson(json, GetPlayerServerTestRequest.class));
        bus.registerDeserializer(GetRegisteredServersTestRequest.WIRE_TYPE,
                json -> gson.fromJson(json, GetRegisteredServersTestRequest.class));
        bus.registerDeserializer(SendPlayerToServerTestRequest.WIRE_TYPE,
                json -> gson.fromJson(json, SendPlayerToServerTestRequest.class));

        bus.registerRequestHandler(GetPlayerServerTestRequest.class, new GetPlayerServerTestHandler()::handle);
        bus.registerRequestHandler(GetRegisteredServersTestRequest.class, new GetRegisteredServersTestHandler()::handle);
        bus.registerRequestHandler(SendPlayerToServerTestRequest.class, new SendPlayerToServerTestHandler()::handle);
    }
}
