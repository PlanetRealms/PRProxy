package com.planetrealms.proxy.trade;

import com.planetrealms.protocol.event.trade.DownstreamPlayerTradeCancelledEvent;
import com.planetrealms.protocol.event.trade.DownstreamPlayerTradeCountdownSetEvent;
import com.planetrealms.protocol.event.trade.DownstreamPlayerTradeStateEvent;
import com.planetrealms.protocol.event.trade.DownstreamPlayerTradeSuccessEvent;
import com.planetrealms.protocol.event.trade.UpstreamPlayerTradeMutationEvent;
import com.planetrealms.protocol.trade.ProtocolPlayerTradeInfo;
import com.planetrealms.protocol.trade.ProtocolTradeItem;
import com.planetrealms.protocol.trade.ProtocolTradeOffer;
import com.planetrealms.protocol.trade.ProtocolTradeSnapshot;
import com.planetrealms.proxy.ProtocolEventBusType;
import com.velocitypowered.api.scheduler.ScheduledTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

/** Authoritative trade session. Backends only escrow assets and render replicated offers. */
public class ProxyTradeInfo {
    private static final int MAX_ITEMS_PER_PLAYER = 45;

    private enum Phase { OPEN, CANCELLED, COMPLETED }

    private final @NotNull UUID tradeId;
    private final @NotNull Set<@NotNull ProtocolPlayerTradeInfo> playerInfoSet;
    private final @NotNull Map<UUID, Offer> offers = new LinkedHashMap<>();
    private @Nullable ScheduledTask countdownTask;
    private Phase phase = Phase.OPEN;
    private long revision;
    private int countdown = 5;

    public ProxyTradeInfo(@NotNull UUID tradeId, @NotNull Set<ProtocolPlayerTradeInfo> players) {
        this.tradeId = tradeId;
        this.playerInfoSet = Set.copyOf(players);
        players.forEach(info -> this.offers.put(info.playerId(), new Offer()));
    }

    public Set<UUID> getPlayerIds() {
        return Set.copyOf(this.offers.keySet());
    }

    public synchronized @NotNull ProtocolTradeSnapshot mutate(@NotNull UpstreamPlayerTradeMutationEvent event) {
        final Offer offer = this.offers.get(event.getPlayerId());
        if (this.phase != Phase.OPEN || offer == null || event.getExpectedRevision() != this.revision)
            return this.snapshot(false);

        boolean changed = false;
        switch (event.getMutation()) {
            case ADD_ITEM -> {
                final ProtocolTradeItem item = event.getItem();
                if (item != null && item.itemId() != null && item.itemNbt() != null
                        && !item.itemNbt().isBlank() && !offer.accepted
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

    public synchronized boolean cancel(@NotNull UUID playerId) {
        if (this.phase != Phase.OPEN || !this.offers.containsKey(playerId))
            return false;
        this.phase = Phase.CANCELLED;
        this.cancelCountdown();
        for (String server : this.playerInfoSet.stream().map(ProtocolPlayerTradeInfo::playerServer).distinct().toList())
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                    .postToServer(new DownstreamPlayerTradeCancelledEvent(this.tradeId, playerId), server);
        return true;
    }

    private @NotNull ProtocolTradeSnapshot snapshot(boolean accepted) {
        final List<ProtocolTradeOffer> values = new ArrayList<>();
        for (Map.Entry<UUID, Offer> entry : this.offers.entrySet()) {
            final Offer offer = entry.getValue();
            values.add(new ProtocolTradeOffer(entry.getKey(), List.copyOf(offer.items.values()),
                    offer.money, offer.accepted));
        }
        return new ProtocolTradeSnapshot(this.tradeId, this.revision, accepted, List.copyOf(values));
    }

    private void broadcastState(ProtocolTradeSnapshot snapshot) {
        for (String server : this.playerInfoSet.stream().map(ProtocolPlayerTradeInfo::playerServer).distinct().toList())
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
                    this.phase = Phase.COMPLETED;
                    this.cancelCountdown();
                    final ProtocolTradeSnapshot finalState = this.snapshot(true);
                    for (ProtocolPlayerTradeInfo info : this.playerInfoSet)
                        INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).postToServer(
                                new DownstreamPlayerTradeSuccessEvent(this.tradeId, info.playerId(), finalState),
                                info.playerServer());
                    INSTANCE.getProxyTradeManager().remove(this.tradeId);
                    return;
                }
                this.broadcastCountdown();
            }
        }).repeat(1L, TimeUnit.SECONDS).schedule();
    }

    private void broadcastCountdown() {
        for (String server : this.playerInfoSet.stream().map(ProtocolPlayerTradeInfo::playerServer).distinct().toList())
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK).postToServer(
                    new DownstreamPlayerTradeCountdownSetEvent(this.tradeId, this.countdown), server);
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
