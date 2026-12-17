package com.calitrack.food.off;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class OffRequestThrottleTest {

    private static final class MovableClock extends Clock {
        private Instant now = Instant.parse("2026-12-17T10:00:00Z");

        void advance(Duration time) {
            now = now.plus(time);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void refusesRequestsOverTheLimitUntilTheWindowPasses() {
        MovableClock clock = new MovableClock();
        OffRequestThrottle throttle = new OffRequestThrottle(2, Duration.ofMinutes(1), clock);

        assertThat(throttle.tryAcquire()).isTrue();
        assertThat(throttle.tryAcquire()).isTrue();
        assertThat(throttle.tryAcquire()).isFalse();

        clock.advance(Duration.ofSeconds(61));

        assertThat(throttle.tryAcquire()).isTrue();
    }
}
