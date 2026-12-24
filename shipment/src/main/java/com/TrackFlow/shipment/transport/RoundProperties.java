package com.TrackFlow.shipment.transport;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Times of the rounds of a day, in the time zone of the deliveries. No planned round on Sunday. */
@Validated
@ConfigurationProperties("shipment.rounds")
public record RoundProperties(@NotNull List<LocalTime> plannedTimes) {

    public List<LocalTime> plannedTimesOf(LocalDate day) {
        return day.getDayOfWeek() == DayOfWeek.SUNDAY ? List.of() : plannedTimes;
    }
}
