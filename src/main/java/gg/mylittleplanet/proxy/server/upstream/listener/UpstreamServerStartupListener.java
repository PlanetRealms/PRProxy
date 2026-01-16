package gg.mylittleplanet.proxy.server.upstream.listener;

import gg.mylittleplanet.protocol.event.ProtocolEventSubscriber;
import gg.mylittleplanet.protocol.event.server.UpstreamServerStartupEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import org.jetbrains.annotations.NotNull;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPProxyListener(UpstreamServerStartupEvent.class)
public class UpstreamServerStartupListener implements ProtocolEventSubscriber<UpstreamServerStartupEvent> {

    @Override
    public void onEventInternal(@NotNull UpstreamServerStartupEvent event) {
        System.out.println("ADD ORIGIN SERVER " + event.getOriginServerId() + " " + event.getServerData());
        INSTANCE.getBackendServerManager().add(event.getOriginServerId(), event.getServerData());
    }
}
