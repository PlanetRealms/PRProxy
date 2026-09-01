package com.planetrealms.proxy.server.upstream.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.server.UpstreamServerStartupEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.proxy.balancing.impl.social.SocialServerStateManager;
import com.planetrealms.proxy.server.BackendServerManager;
import com.planetrealms.proxy.server.BackendServerType;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamServerStartupEvent.class)
public class UpstreamServerStartupListener implements ProtocolRPCEventSubscriber<UpstreamServerStartupEvent> {
    private final SocialServerStateManager socialServerStateManager = INSTANCE.getSocialServerStateManager();
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamServerStartupEvent event) {
        backendServerManager.add(event.getOriginServerId(), event.getServerData());

        final var serverType = BackendServerType.getServerType(event.getServerData().serverType());
        if (serverType.isSocial())
            socialServerStateManager.register(event.getOriginServerId());

        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, true));
    }
}
