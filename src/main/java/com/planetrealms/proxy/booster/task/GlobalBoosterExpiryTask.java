package com.planetrealms.proxy.booster.task;

import com.planetrealms.proxy.booster.GlobalBoosterManager;
import lombok.RequiredArgsConstructor;

/** Executed by Velocity; only the proxy removes expired global boosters. */
@RequiredArgsConstructor
public class GlobalBoosterExpiryTask implements Runnable {
    private final GlobalBoosterManager manager;

    @Override
    public void run() {
        this.manager.expireBoosters();
    }
}
