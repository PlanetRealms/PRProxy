package com.planetrealms.proxy.server.upstream.listener;

import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.protocol.event.ProtocolRPCEventSubscriber;
import com.planetrealms.protocol.event.server.UpstreamServerStartupEvent;
import com.planetrealms.protocol.annotation.PRRemoteListener;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.balancing.impl.social.SocialServerStateManager;
import com.planetrealms.proxy.connection.queue.QueueReleaseTask;
import com.planetrealms.proxy.server.BackendServerManager;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRRemoteListener(UpstreamServerStartupEvent.class)
public class UpstreamServerStartupListener implements ProtocolRPCEventSubscriber<UpstreamServerStartupEvent> {
    private final SocialServerStateManager socialServerStateManager = INSTANCE.getSocialServerStateManager();
    private final QueueReleaseTask queueReleaseTask = INSTANCE.getQueueReleaseTask();
    private final BackendServerManager backendServerManager = INSTANCE.getBackendServerManager();

    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEventInternal(@NotNull UpstreamServerStartupEvent event) {
        backendServerManager.add(event.getOriginServerId(), event.getServerData());

        final var serverType = event.getServerData().serverType();
        if (serverType == ProtocolServerType.LOBBY || serverType == ProtocolServerType.NETHER)
            socialServerStateManager.register(event.getOriginServerId());

        queueReleaseTask.requestRelease("backend startup: " + event.getOriginServerId());
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, true));
    }
}
