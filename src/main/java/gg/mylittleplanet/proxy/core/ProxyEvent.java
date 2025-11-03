package gg.mylittleplanet.proxy.core;

import gg.mylittleplanet.event.impl.rabbitmq.RabbitEvent;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

@Getter
public abstract class ProxyEvent implements RabbitEvent {
    private final @NotNull String instanceId;

    public ProxyEvent() {
        this.instanceId = MLPProxy.INSTANCE.getServerId();
    }

    @Override
    public final @NotNull String getEventId() {
        return this.getClass().getAnnotation(MLPProxyEvent.class).value();
    }
}
