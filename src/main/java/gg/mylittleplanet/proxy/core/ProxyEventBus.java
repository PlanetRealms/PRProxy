package gg.mylittleplanet.proxy.core;

import com.google.gson.Gson;
import com.rabbitmq.client.Channel;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitEventBus;
import gg.mylittleplanet.proxy.logger.DebugSource;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;

public class ProxyEventBus extends RabbitEventBus<ProxyEvent> {

    public ProxyEventBus(@NotNull String exchangeName, @NotNull Gson gson, @NotNull Channel channel, @NotNull String instanceId) {
        super(exchangeName, gson, channel, instanceId, ProxyEvent.class);
    }

    @Override
    public void post(@NotNull ProxyEvent event) {
        final String className = event.getClass().getSimpleName();
        DEBUG_LOGGER.debug(
                DebugSource.PROXY_EVENT_BUS,
                "Posting event: %s".formatted(className)
        );
        this.handlePlanetEventDebug(event, "Posting of planet event: %s".formatted(event));
        super.post(event);
    }

    @Override
    public void postToServer(@NotNull ProxyEvent event, @NotNull String targetInstance) {
        final String className = event.getClass().getSimpleName();
        DEBUG_LOGGER.debug(
                DebugSource.PROXY_EVENT_BUS,
                "Posting event to server: %s -> %s".formatted(className, targetInstance)
        );
        this.handlePlanetEventDebug(event, "Posting of planet event to server: %s -> %s".formatted(event, targetInstance));
        super.postToServer(event, targetInstance);
    }

    private void handlePlanetEventDebug(@NotNull ProxyEvent event, @NotNull String msg) {
        if (event.getClass().getSimpleName().toLowerCase().contains("planet"))
            DEBUG_LOGGER.debug(DebugSource.PLANET_EVENTS, msg);
    }
}
