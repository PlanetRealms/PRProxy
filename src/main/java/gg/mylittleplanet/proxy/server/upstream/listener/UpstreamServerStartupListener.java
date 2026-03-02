package gg.mylittleplanet.proxy.server.upstream.listener;

import gg.mylittleplanet.event.impl.rabbitmq.rpc.RPCResponse;
import gg.mylittleplanet.protocol.event.ProtocolRPCEventSubscriber;
import gg.mylittleplanet.protocol.event.server.UpstreamServerStartupEvent;
import gg.mylittleplanet.protocol.annotation.MLPRemoteListener;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

@MLPRemoteListener(UpstreamServerStartupEvent.class)
public class UpstreamServerStartupListener implements ProtocolRPCEventSubscriber<UpstreamServerStartupEvent> {

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamServerStartupEvent event) {
        INSTANCE.getBackendServerManager().add(event.getOriginServerId(), event.getServerData());
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, true));
    }
}
