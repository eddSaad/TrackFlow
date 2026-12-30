package com.TrackFlow.shipment.delivery;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** The current moment, and the current day and time in the time zone of the deliveries. */
@Component
@RequiredArgsConstructor
public class DeliveryClock {

    private final DeliveryProperties properties;
    private final Clock clock;

    public Instant instant() {
        return clock.instant();
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock.withZone(properties.timeZone()));
    }

    public LocalDate today() {
        return now().toLocalDate();
    }

    public Instant startOfToday() {
        return startOf(today());
    }

    public Instant startOf(LocalDate day) {
        return day.atStartOfDay(properties.timeZone()).toInstant();
    }

    public LocalDate dayOf(Instant moment) {
        return LocalDate.ofInstant(moment, properties.timeZone());
    }
}
