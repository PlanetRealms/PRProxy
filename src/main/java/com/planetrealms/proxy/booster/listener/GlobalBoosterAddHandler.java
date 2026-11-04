package com.planetrealms.proxy.booster.listener;

import com.planetrealms.protocol.annotation.PRRequestListener;
import com.planetrealms.protocol.communication.RequestHandler;

import com.planetrealms.protocol.communication.booster.GlobalBoosterAddRequest;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@NotNullByDefault
@PRRequestListener(GlobalBoosterAddRequest.class)
public class GlobalBoosterAddHandler implements RequestHandler<GlobalBoosterAddRequest, Boolean> {
    @Override
    public CompletableFuture<Boolean> handle(GlobalBoosterAddRequest event) {
        return CompletableFuture.supplyAsync(() ->
                INSTANCE.getGlobalBoosterManager().addBooster(event.getBooster())
        );
    }
}
