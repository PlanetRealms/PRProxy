package com.planetrealms.proxy.test;

import com.planetrealms.event.EventSubscription;
import com.planetrealms.event.bus.EventBus;
import com.planetrealms.event.bus.SimpleEventBus;
import com.planetrealms.event.impl.rabbitmq.RabbitEvent;
import com.planetrealms.event.impl.rabbitmq.RabbitEventBus;
import com.planetrealms.event.registry.EventRegistry;
import com.planetrealms.event.registry.SimpleEventRegistry;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.proxy.PRConfig;
import com.planetrealms.proxy.PRProxy;
import com.rabbitmq.client.Channel;
import org.jetbrains.annotations.NotNull;

public final class ProxyTestInfrastructure {
    private final PRProxy plugin;
    private EventRegistry<RabbitEvent> localEventRegistry;
    private EventBus<RabbitEvent> localEventBus;
    private RabbitEventBus<RabbitEvent> proxyTestEventBus;

    public ProxyTestInfrastructure(PRProxy plugin) {
        this.plugin = plugin;
    }

    public void initialize() throws Exception {
        this.localEventRegistry = new SimpleEventRegistry<>(RabbitEvent.class);
        this.localEventBus = new SimpleEventBus<>(localEventRegistry, new EventBus.EventExceptionHandler() {
            @Override
            public <E> void eventExceptionCaught(
                    @NotNull EventBus<? super E> bus,
                    @NotNull EventSubscription<? super E, ?> subscription,
                    @NotNull E event,
                    @NotNull Throwable throwable
            ) {
                PRProxy.DEBUG_LOGGER.error(
                        DebugSourceImpl.RABBITMQ,
                        "Error dispatching test event: " + event.getClass().getName(),
                        throwable
                );
            }
        });

        ProxyTestEventRegistrations.registerAll(localEventRegistry);

        final Channel channel = plugin.getRabbitManager().createChannel();
        final String exchange = PRConfig.Test.EXCHANGE.get();
        final String queueName = plugin.getServerId() + ".test.proxy.events";

        this.proxyTestEventBus = new RabbitEventBus<>(
                exchange,
                plugin.getGson(),
                channel,
                plugin.getServerId(),
                localEventBus,
                localEventRegistry
        );

        plugin.getRabbitManager().declareAndBindEphemeralQueue(
                queueName,
                exchange,
                10000L,
                RabbitEventBus.BROADCAST_KEY,
                plugin.getServerId(),
                "proxy"
        );

        this.proxyTestEventBus.startListening(queueName);
    }
}