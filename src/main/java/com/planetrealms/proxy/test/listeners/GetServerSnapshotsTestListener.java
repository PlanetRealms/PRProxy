package com.planetrealms.proxy.test.listeners;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCEventSubscriber;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCResponse;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.testevents.proxy.ServerSnapshot;
import com.planetrealms.testevents.proxy.impl.GetServerSnapshotsEvent;
import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
public final class GetServerSnapshotsTestListener implements RPCEventSubscriber<GetServerSnapshotsEvent> {
    @Override
    public @NotNull CompletableFuture<RPCResponse<?>> onEvent(@NotNull GetServerSnapshotsEvent event) {
        final List<ServerSnapshot> snapshots = PRProxy.INSTANCE.getGameServerManager().getValues().stream()
                .filter(server -> event.getServerType() == null || server.getServerType().getProtocolType() == event.getServerType())
                .map(this::snapshot)
                .sorted(java.util.Comparator.comparing(ServerSnapshot::serverId))
                .toList();
        return CompletableFuture.completedFuture(RPCResponse.forEvent(event, snapshots));
    }
    private @NotNull ServerSnapshot snapshot(@NotNull GameServer server) {
        final Set<String> players = server.getRegisteredServer()
                .map(registered -> registered.getPlayersConnected().stream()
                        .map(Player::getUsername).collect(Collectors.toUnmodifiableSet()))
                .orElse(Set.of());
        return new ServerSnapshot(server.getServerId(), server.getServerType().getProtocolType(), server.getServerStatus().name(), players);
    }
}
