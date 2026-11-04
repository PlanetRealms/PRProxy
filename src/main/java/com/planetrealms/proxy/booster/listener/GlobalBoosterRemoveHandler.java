package com.planetrealms.proxy.booster.listener;

import com.planetrealms.protocol.communication.booster.GlobalBoosterRemoveRequest;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
public class GlobalBoosterRemoveHandler  {
    public CompletableFuture<Boolean> handle(GlobalBoosterRemoveRequest event) {
        return CompletableFuture.supplyAsync(() ->
                INSTANCE.getGlobalBoosterManager().removeBooster(event.getBoosterId())
        );
    }
}
