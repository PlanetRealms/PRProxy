package com.planetrealms.proxy.booster.listener;

import com.planetrealms.protocol.annotation.PRRequestListener;
import com.planetrealms.protocol.communication.RequestHandler;

import com.planetrealms.protocol.communication.booster.GlobalBoosterRemoveRequest;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
@PRRequestListener(GlobalBoosterRemoveRequest.class)
public class GlobalBoosterRemoveHandler implements RequestHandler<GlobalBoosterRemoveRequest, Boolean> {
    @Override
    public CompletableFuture<Boolean> handle(GlobalBoosterRemoveRequest event) {
        return CompletableFuture.supplyAsync(() ->
                INSTANCE.getGlobalBoosterManager().removeBooster(event.getBoosterId())
        );
    }
}
