package com.planetrealms.proxy.connection.queue;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.OptionalLong;
import java.util.concurrent.TimeUnit;

public class QueueReleaseActivityTracker {

    private static final int MAX_SAMPLES = 20;
    private static final long SAMPLE_WINDOW_MILLIS =
            TimeUnit.MINUTES.toMillis(5);

    private final Deque<Long> releases = new ArrayDeque<>();

    public synchronized void recordRelease() {
        long now = System.currentTimeMillis();

        releases.addLast(now);
        removeExpired(now);

        while (releases.size() > MAX_SAMPLES) {
            releases.removeFirst();
        }
    }

    /**
     * Returns the estimated number of seconds required for one queued player
     * to be released.
     */
    public synchronized OptionalLong getAverageReleaseSeconds() {
        removeExpired(System.currentTimeMillis());

        if (releases.size() < 2) {
            return OptionalLong.empty();
        }

        Long previous = null;
        long totalInterval = 0L;
        int intervals = 0;

        for (Long release : releases) {
            if (previous != null) {
                totalInterval += release - previous;
                intervals++;
            }

            previous = release;
        }

        if (intervals == 0) {
            return OptionalLong.empty();
        }

        long averageMillis = totalInterval / intervals;
        long averageSeconds = Math.max(
                1L,
                TimeUnit.MILLISECONDS.toSeconds(averageMillis)
        );

        return OptionalLong.of(averageSeconds);
    }

    public synchronized OptionalLong estimateSeconds(int playersAhead) {
        if (playersAhead <= 0) {
            return OptionalLong.of(0L);
        }

        OptionalLong averageReleaseSeconds =
                getAverageReleaseSeconds();

        if (averageReleaseSeconds.isEmpty()) {
            return OptionalLong.empty();
        }

        return OptionalLong.of(
                playersAhead
                        * averageReleaseSeconds.getAsLong()
        );
    }

    private void removeExpired(long now) {
        long cutoff = now - SAMPLE_WINDOW_MILLIS;

        while (!releases.isEmpty()
                && releases.peekFirst() < cutoff) {
            releases.removeFirst();
        }
    }
}