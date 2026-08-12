package com.planetrealms.proxy.balancing.impl.social;

import com.planetrealms.proxy.PRConfig.JoinRate;

import java.util.ArrayDeque;
import java.util.Deque;

public class JoinActivityTracker {
    private final Deque<Long> joins = new ArrayDeque<>();

    public synchronized void record() {
        removeExpired();
        joins.addLast(System.currentTimeMillis());
    }

    public synchronized double getRate() {
        removeExpired();
        return joins.isEmpty() ? 0D : joins.size() / (JoinRate.TIME_WINDOW.get() / 1000D);
    }

    private void removeExpired() {
        long cutoff = System.currentTimeMillis() - JoinRate.TIME_WINDOW.get();
        while (!joins.isEmpty() && joins.peekFirst() < cutoff)
            joins.removeFirst();
    }
}