package com.TrackFlow.shipment;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Stopped at a moment of Casablanca that each test can change. */
class MutableClock extends Clock {

    static final ZoneId CASABLANCA = ZoneId.of("Africa/Casablanca");

    private volatile Instant instant;

    void set(LocalDateTime moment) {
        instant = moment.atZone(CASABLANCA).toInstant();
    }

    void forward(Duration duration) {
        instant = instant.plus(duration);
    }

    @Override
    public Instant instant() {
        return instant;
    }

    @Override
    public ZoneId getZone() {
        return CASABLANCA;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant, zone);
    }
}
