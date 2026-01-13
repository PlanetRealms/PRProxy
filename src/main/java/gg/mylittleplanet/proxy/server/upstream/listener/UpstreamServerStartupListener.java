package gg.mylittleplanet.proxy.server.upstream.listener;

import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.protocol.event.server.UpstreamServerStartupEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamServerStartupEvent.class)
public class UpstreamServerStartupListener implements EventSubscriber<UpstreamServerStartupEvent> {

    @Override
    public void onEvent(@NotNull UpstreamServerStartupEvent event) {
        INSTANCE.getBackendServerManager().add(event.getOriginServerId(), event.getServerData());
    }
}
