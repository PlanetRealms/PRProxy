package com.planetrealms.proxy.trade;

import com.velocitypowered.api.scheduler.ScheduledTask;
import com.planetrealms.protocol.event.trade.DownstreamPlayerTradeCountdownSetEvent;
import com.planetrealms.protocol.event.trade.DownstreamPlayerTradeSuccessEvent;
import com.planetrealms.protocol.trade.ProtocolPlayerTradeInfo;
import com.planetrealms.proxy.ProtocolEventBusType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@RequiredArgsConstructor
@Getter
public class ProxyTradeInfo {
    private final @NotNull UUID tradeId;
    private final @NotNull Set<@NotNull ProtocolPlayerTradeInfo> playerInfoSet;
    private final @NotNull Map<@NotNull UUID, @NotNull Boolean> playerStatus;
    private @Nullable ScheduledTask countdownTask;
    private int countdown;

    public void attemptStartCountdown() {
        if (this.playerStatus.values().stream().allMatch(status -> status)) {
            this.countdown = 5;
            this.countdownTask = INSTANCE.getServer().getScheduler().buildTask(INSTANCE, task -> {
                        this.countdown--;
                        if (this.countdown <= 0) {
                            task.cancel();
                            this.sendConfirmation();
                            return;
                        }

                        this.broadcastCountdown();
                    })
                    .repeat(1, TimeUnit.SECONDS)
                    .schedule();
        }
    }

    public void cancelCountdown() {
        if (this.countdownTask == null) return;

        this.countdown = 5;
        this.countdownTask.cancel();
        this.broadcastCountdown();
    }

    public void sendConfirmation() {
        for (ProtocolPlayerTradeInfo info : this.playerInfoSet) {
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                    .postToServer(
                            new DownstreamPlayerTradeSuccessEvent(
                                    this.tradeId,
                                    info.playerId()
                            ),
                            info.playerServer()
                    );
        }
    }

    private void broadcastCountdown() {
        for (ProtocolPlayerTradeInfo info : this.playerInfoSet) {
            INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                    .postToServer(
                            new DownstreamPlayerTradeCountdownSetEvent(
                                    this.tradeId,
                                    this.countdown
                            ),
                            info.playerServer()
                    );
        }
    }
}
