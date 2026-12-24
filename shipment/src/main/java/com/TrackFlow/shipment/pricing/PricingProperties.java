package com.TrackFlow.shipment.pricing;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

/** Prices in MAD. */
@Validated
@ConfigurationProperties("shipment.pricing")
public record PricingProperties(
        @NotNull @PositiveOrZero BigDecimal base,
        @NotNull @PositiveOrZero BigDecimal includedWeightKg,
        @NotNull @PositiveOrZero BigDecimal perExtraKg,
        @NotNull @PositiveOrZero BigDecimal perDistanceStep,
        @Positive int distanceStepKm,
        @NotNull @PositiveOrZero BigDecimal homeDelivery
) {
}
