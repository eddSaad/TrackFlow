package com.TrackFlow.payment;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Stopped at a moment that each test can change. */
class MutableClock extends Clock {

    private volatile Instant instant;

    void set(String moment) {
        instant = Instant.parse(moment);
    }

    @Override
    public Instant instant() {
        return instant;
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant, zone);
    }
}
