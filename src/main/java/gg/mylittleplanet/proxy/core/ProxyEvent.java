package gg.mylittleplanet.proxy.core;

import gg.mylittleplanet.event.impl.rabbitmq.RabbitEvent;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

@Getter
public abstract class ProxyEvent implements RabbitEvent {
    private final @NotNull String originServerId;
    private final @NotNull String eventId;

    public ProxyEvent() {
        this.originServerId = MLPProxy.INSTANCE.getServerId();
        this.eventId = this.getClass().getAnnotation(MLPProxyEvent.class).value();
    }

    @Override
    public final @NotNull String getEventId() { // not using Lombok here, I want it to be final so no overrides
        return this.eventId;
    }
}
