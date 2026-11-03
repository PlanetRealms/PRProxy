package com.planetrealms.proxy.trade;

import com.planetrealms.protocol.event.trade.DownstreamPlayerTradeCancelledEvent;
import com.planetrealms.protocol.event.trade.DownstreamPlayerTradePrepareEvent;
import com.planetrealms.protocol.event.trade.DownstreamPlayerTradeCountdownSetEvent;
import com.planetrealms.protocol.event.trade.DownstreamPlayerTradeStateEvent;
import com.planetrealms.protocol.event.trade.DownstreamPlayerTradeSuccessEvent;
import com.planetrealms.protocol.event.trade.UpstreamPlayerTradeMutationEvent;
import com.planetrealms.protocol.trade.ProtocolPlayerTradeInfo;
import com.planetrealms.protocol.trade.ProtocolTradeItem;
import com.planetrealms.protocol.trade.ProtocolTradeOffer;
import com.planetrealms.protocol.trade.ProtocolTradeSnapshot;
import com.planetrealms.protocol.logging.DebugSourceImpl;
import com.planetrealms.proxy.ProtocolEventBusType;
import com.velocitypowered.api.scheduler.ScheduledTask;
import lombok.Getter;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

/**
 * Authoritative trade session. Backends only escrow assets and render replicated offers.
 */
@NotNullByDefault
public class ProxyTradeInfo {
    private static final int MAX_ITEMS_PER_PLAYER = 45;

    private enum Phase {OPEN, PREPARING, CANCELLED, COMPLETED}

    @Getter
    private final UUID tradeId;
    private final Set<ProtocolPlayerTradeInfo> playerInfoSet;
    private final Map<UUID, Offer> offers = new LinkedHashMap<>();
    private @Nullable ScheduledTask countdownTask;
    private Phase phase = Phase.OPEN;
    private long revision;
    private int countdown = 5;

    public ProxyTradeInfo(UUID tradeId, Set<ProtocolPlayerTradeInfo> players) {
        this.tradeId = tradeId;
        this.playerInfoSet = Set.copyOf(players);
        players.forEach(info -> this.offers.put(info.playerId(), new Offer()));
    }

    @UnmodifiableView
    public Set<UUID> getPlayerIds() {
        return Collections.unmodifiableSet(this.offers.keySet());
    }

    public synchronized ProtocolTradeSnapshot mutate(UpstreamPlayerTradeMutationEvent event) {
        final Offer offer = this.offers.get(event.getPlayerId());
        if (this.phase != Phase.OPEN || offer == null || event.getExpectedRevision() != this.revision)
            return this.snapshot(false);

        boolean changed = false;
        switch (event.getMutation()) {
            case ADD_ITEM -> {
                final ProtocolTradeItem item = event.getItem();
                if (item != null && !item.itemNbt().isBlank() && !offer.accepted
                        && offer.items.size() < MAX_ITEMS_PER_PLAYER
                        && !offer.items.containsKey(item.itemId())) {
                    offer.items.put(item.itemId(), item);
                    changed = true;
                }
            }
            case REMOVE_ITEM -> {
                if (!offer.accepted && event.getItemId() != null)
                    changed = offer.items.remove(event.getItemId()) != null;
            }
            case SET_MONEY -> {
                if (!offer.accepted && event.getMoney() >= 0 && offer.money != event.getMoney()) {
                    offer.money = event.getMoney();
                    changed = true;
                }
            }
            case SET_ACCEPT -> {
                if (offer.accepted != event.isAccepted()) {
                    offer.accepted = event.isAccepted();
                    changed = true;
                }
            }
        }
        if (!changed)
            return this.snapshot(false);

        if (event.getMutation() != com.planetrealms.protocol.trade.TradeMutation.SET_ACCEPT) {
            for (Offer value : this.offers.values())
                value.accepted = false;
        }

        this.revision++;
        this.cancelCountdown();

        final ProtocolTradeSnapshot snapshot = this.snapshot(true);
        this.broadcastState(snapshot);
        this.broadcastCountdown();

        if (this.offers.values().stream().allMatch(value -> value.accepted))
            this.startCountdown();

        return snapshot;
    }

    public synchronized boolean cancel(UUID playerId) {
        return this.offers.containsKey(playerId) && this.cancelInternal(playerId);
    }

    /**
     * Cancel trades involving a stopped backend and notify surviving participants.
     */
    public synchronized boolean cancelForServer(String serverId) {
        return this.playerInfoSet.stream().anyMatch(info -> info.playerServer().equals(serverId))
                && this.cancelInternal(new UUID(0L, 0L));
    }

    private boolean cancelInternal(UUID cancelledBy) {
        if (this.phase != Phase.OPEN && this.phase != Phase.PREPARING)
            return false;

        this.phase = Phase.CANCELLED;
        this.cancelCountdown();
        this.broadcastCancellation(cancelledBy);
        return true;
    }

    private ProtocolTradeSnapshot snapshot(boolean accepted) {
        final List<ProtocolTradeOffer> values = new ArrayList<>();
        for (Map.Entry<UUID, Offer> entry : this.offers.entrySet()) {
            final Offer offer = entry.getValue();
            values.add(new ProtocolTradeOffer(
                    entry.getKey(),
                    List.copyOf(offer.items.values()),
                    offer.money,
                    offer.accepted
            ));
        }
        return new ProtocolTradeSnapshot(this.tradeId, this.revision, accepted, List.copyOf(values));
    }

    private void broadcastState(ProtocolTradeSnapshot snapshot) {
        for (String server : this.playerInfoSet.stream()
                .map(ProtocolPlayerTradeInfo::playerServer)
                .distinct()
                .toList()
        )
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                    .postToServer(new DownstreamPlayerTradeStateEvent(snapshot), server);
    }

    private void startCountdown() {
        if (this.countdownTask != null || this.phase != Phase.OPEN)
            return;

        this.countdown = 5;
        this.countdownTask = INSTANCE.getServer().getScheduler().buildTask(INSTANCE, _ -> {
                    synchronized (this) {
                        if (this.phase != Phase.OPEN || !this.offers.values().stream().allMatch(value -> value.accepted))
                            return;

                        if (--this.countdown <= 0) {
                            this.phase = Phase.PREPARING;
                            this.cancelCountdown();
                            this.prepareSettlement(this.snapshot(true));
                            return;
                        }
                        this.broadcastCountdown();
                    }
                })
                .repeat(1L, TimeUnit.SECONDS)
                .schedule();
    }

    /**
     * The proxy coordinates the transaction, but cannot access the actual Bukkit inventories.
     * Both authoritative backends must confirm that their reserved assets still match the
     * frozen offer before any success notification may be sent.
     */
    private void prepareSettlement(ProtocolTradeSnapshot finalState) {
        final List<CompletableFuture<Boolean>> checks = this.playerInfoSet.stream()
                .map(player -> INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                        .postToServerAndWaitForResponse(
                                new DownstreamPlayerTradePrepareEvent(this.tradeId, player.playerId(), finalState),
                                player.playerServer()
                        )
                        .handle((ready, ex) -> {
                            if (ex != null) {
                                DEBUG_LOGGER.error(DebugSourceImpl.PLAYER_TRADE,
                                        "Failed to verify trade escrow for player " + player.playerId(), ex);
                                return false;
                            }
                            return ready;
                        })
                        .completeOnTimeout(false, 15L, TimeUnit.SECONDS))
                .toList();

        CompletableFuture.allOf(checks.toArray(CompletableFuture[]::new)).thenRun(() -> {
            synchronized (this) {
                if (this.phase != Phase.PREPARING)
                    return;

                if (checks.stream().anyMatch(check -> !check.join())) {
                    this.phase = Phase.CANCELLED;
                    // No player initiated this cancellation; use a sentinel ID.
                    this.broadcastCancellation(new UUID(0L, 0L));
                } else {
                    this.phase = Phase.COMPLETED;
                    for (ProtocolPlayerTradeInfo player : this.playerInfoSet) {
                        try {
                            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).postToServer(
                                    new DownstreamPlayerTradeSuccessEvent(this.tradeId, player.playerId(), finalState),
                                    player.playerServer()
                            );
                        } catch (Exception ex) {
                            DEBUG_LOGGER.error(DebugSourceImpl.PLAYER_TRADE,
                                    "Failed to notify " + player.playerServer() + " of committed trade " + this.tradeId,
                                    ex);
                        }
                    }
                }
                INSTANCE.getProxyTradeManager().remove(this.tradeId);
            }
        });
    }

    private void broadcastCancellation(UUID cancelledBy) {
        for (String server : this.playerInfoSet.stream().map(ProtocolPlayerTradeInfo::playerServer).distinct().toList()) {
            try {
                INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).postToServer(
                        new DownstreamPlayerTradeCancelledEvent(this.tradeId, cancelledBy),
                        server
                );
            } catch (Exception ex) {
                DEBUG_LOGGER.error(
                        DebugSourceImpl.PLAYER_TRADE,
                        "Failed to notify " + server + " of cancelled trade " + this.tradeId,
                        ex
                );
            }
        }
    }

    private void broadcastCountdown() {
        for (String server : this.playerInfoSet.stream()
                .map(ProtocolPlayerTradeInfo::playerServer)
                .distinct()
                .toList()
        )
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).postToServer(
                    new DownstreamPlayerTradeCountdownSetEvent(this.tradeId, this.countdown),
                    server
            );
    }

    private void cancelCountdown() {
        if (this.countdownTask != null) {
            this.countdownTask.cancel();
            this.countdownTask = null;
        }
        this.countdown = 5;
    }

    private static final class Offer {
        private final Map<UUID, ProtocolTradeItem> items = new LinkedHashMap<>();
        private long money;
        private boolean accepted;
    }
}
