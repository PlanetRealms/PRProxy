package gg.mylittleplanet.proxy.server.upstream.listener;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.protocol.event.server.UpstreamServerPingResponseEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.server.BackendServerPingManager;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamServerPingResponseEvent.class)
public class UpstreamServerPingResponseListener implements EventSubscriber<UpstreamServerPingResponseEvent> {
    private final BackendServerPingManager backendServerPingManager = INSTANCE.getBackendServerPingManager();

    @Override
    public void onEvent(@NotNull UpstreamServerPingResponseEvent event) {
        this.backendServerPingManager.onResponse(event.getOriginServerId());
    }
}
