package gg.mylittleplanet.proxy.server.upstream.listener;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.server.UpstreamServerPingResponseEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.server.BackendServerPingManager;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamServerPingResponseEvent.class)
public class UpstreamServerPingResponseListener implements ProtocolEventSubscriber<UpstreamServerPingResponseEvent> {
    private final BackendServerPingManager backendServerPingManager = INSTANCE.getBackendServerPingManager();

    @Override
    public void onEventInternal(@NotNull UpstreamServerPingResponseEvent event) {
        this.backendServerPingManager.onResponse(event.getOriginServerId());
    }
}
