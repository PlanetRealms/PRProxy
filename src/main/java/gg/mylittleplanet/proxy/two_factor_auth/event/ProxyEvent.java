package gg.mylittleplanet.proxy.two_factor_auth.event;

import gg.mylittleplanet.event.impl.rabbitmq.RabbitEvent;
import gg.mylittleplanet.proxy.MLPProxy;
import org.jetbrains.annotations.NotNull;

public abstract class ProxyEvent implements RabbitEvent {

    @Override
    public @NotNull String getInstanceId() {
        return MLPProxy.INSTANCE.getServerId();
    }
}
