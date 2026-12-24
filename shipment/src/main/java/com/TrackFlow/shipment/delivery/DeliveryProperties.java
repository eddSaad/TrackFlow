package com.TrackFlow.shipment.delivery;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.LocalTime;
import java.time.ZoneId;

@Validated
@ConfigurationProperties("shipment.delivery")
public record DeliveryProperties(
        @PositiveOrZero int preparationDays,
        @Positive int kmPerDay,
        @PositiveOrZero int homeDeliveryDays,
        @NotNull LocalTime lastReceptionTime,
        @NotNull ZoneId timeZone,
        @Positive int daysToCollect
) {
}
