package com.calitrack.food.off;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

import org.springframework.stereotype.Component;

/** OFF allows 15 product reads a minute per IP and all users share ours, so stay below that. */
@Component
public class OffRequestThrottle {

    private static final int DEFAULT_MAX_REQUESTS = 12;
    private static final Duration DEFAULT_WINDOW = Duration.ofMinutes(1);

    private final int maxRequests;
    private final Duration window;
    private final Clock clock;
    private final Deque<Instant> recentRequests = new ArrayDeque<>();

    public OffRequestThrottle() {
        this(DEFAULT_MAX_REQUESTS, DEFAULT_WINDOW, Clock.systemUTC());
    }

    OffRequestThrottle(int maxRequests, Duration window, Clock clock) {
        this.maxRequests = maxRequests;
        this.window = window;
        this.clock = clock;
    }

    /** Takes one slot if there is room in the current window. */
    public synchronized boolean tryAcquire() {
        Instant now = clock.instant();
        while (!recentRequests.isEmpty() && recentRequests.peekFirst().isBefore(now.minus(window))) {
            recentRequests.removeFirst();
        }
        if (recentRequests.size() >= maxRequests) {
            return false;
        }
        recentRequests.addLast(now);
        return true;
    }
}
