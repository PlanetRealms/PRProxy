package com.planetrealms.proxy.server.upstream.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.server.UpstreamServerStartupEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamServerStartupEvent.class)
public class UpstreamServerStartupListener implements ProtocolRPCEventSubscriber<UpstreamServerStartupEvent> {

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamServerStartupEvent event) {
        INSTANCE.getBackendServerManager().add(event.getOriginServerId(), event.getServerData());
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, true));
    }
}
