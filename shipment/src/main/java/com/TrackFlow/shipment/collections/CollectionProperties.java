package com.TrackFlow.shipment.collections;

import com.TrackFlow.shipment.entities.enums.HalfDay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.LocalTime;

/** Rules of the collections at home. The times are in the time zone of the deliveries. */
@Validated
@ConfigurationProperties("shipment.collections")
public record CollectionProperties(
        @Positive int maxVisits,
        @Positive int maxDaysAhead,
        @NotNull @Valid Times morning,
        @NotNull @Valid Times afternoon
) {

    public LocalTime endOf(HalfDay halfDay) {
        return switch (halfDay) {
            case MORNING -> morning.end();
            case AFTERNOON -> afternoon.end();
        };
    }

    public record Times(@NotNull LocalTime start, @NotNull LocalTime end) {

        @AssertTrue(message = "the end must be after the start")
        boolean isInOrder() {
            return start == null || end == null || start.isBefore(end);
        }
    }
}
