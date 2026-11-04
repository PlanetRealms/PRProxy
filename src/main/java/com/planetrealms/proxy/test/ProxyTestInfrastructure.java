package com.planetrealms.proxy.test;

import com.planetrealms.event.impl.rabbitmq.RabbitMessage;
import com.planetrealms.event.impl.rabbitmq.RabbitMessageBus;
import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.PRProxy;
import com.rabbitmq.client.Channel;

/**
 * Separate RabbitMQ exchange for orchestration tests.
 * Test RPC requests intentionally do not enter the production PRCommunication bus.
 */
public final class ProxyTestInfrastructure {
    private final PRProxy plugin;
    private RabbitMessageBus<RabbitMessage> proxyTestBus;

    public ProxyTestInfrastructure(PRProxy plugin) {
        this.plugin = plugin;
    }

    public void initialize() throws Exception {
        final Channel channel = plugin.getRabbitManager().createChannel();
        final String exchange = PRConfig.Test.EXCHANGE.get();
        final String queueName = plugin.getServerId() + ".test.proxy.events";

        this.proxyTestBus = new RabbitMessageBus<>(
                RabbitMessage.class, exchange, plugin.getGson(), channel, plugin.getServerId()
        );
        ProxyTestRequestRegistrations.registerAll(this.proxyTestBus, plugin.getGson());

        plugin.getRabbitManager().declareAndBindEphemeralQueue(
                queueName,
                exchange,
                10_000L,
                RabbitMessageBus.BROADCAST_KEY,
                plugin.getServerId()
        );
        this.proxyTestBus.startListening(queueName);
    }
}
