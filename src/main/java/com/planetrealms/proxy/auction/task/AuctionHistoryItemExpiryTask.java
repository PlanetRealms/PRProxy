package com.planetrealms.proxy.auction.task;

import com.planetrealms.proxy.auction.history.AuctionHistoryManager;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class AuctionHistoryItemExpiryTask implements Runnable {
    private final AuctionHistoryManager manager;

    @Override
    public void run() {
        manager.expireHistory();
    }
}
