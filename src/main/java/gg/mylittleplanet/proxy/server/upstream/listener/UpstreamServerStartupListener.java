package gg.mylittleplanet.proxy.server.upstream.listener;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.server.UpstreamServerStartupEvent;
import gg.mylittleplanet.protocol.annotation.MLPRemoteListener;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPRemoteListener(UpstreamServerStartupEvent.class)
public class UpstreamServerStartupListener implements ProtocolEventSubscriber<UpstreamServerStartupEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamServerStartupEvent event) {
        INSTANCE.getBackendServerManager().add(event.getOriginServerId(), event.getServerData());
    }
}
