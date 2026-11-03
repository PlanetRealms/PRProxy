package com.planetrealms.proxy.auction.task;

import com.planetrealms.proxy.auction.AuctionHouseManager;
import lombok.RequiredArgsConstructor;

/** Velocity scheduler executes this only on the authoritative proxy. */
@RequiredArgsConstructor
public class AuctionHouseItemExpiryTask implements Runnable {
    private final AuctionHouseManager manager;

    @Override
    public void run() {
        manager.expireItems();
    }
}
