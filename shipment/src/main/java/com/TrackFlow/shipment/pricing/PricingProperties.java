package com.TrackFlow.shipment.pricing;

import com.TrackFlow.shipment.validation.Amount;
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
        @NotNull @Amount BigDecimal base,
        @NotNull @PositiveOrZero BigDecimal includedWeightKg,
        @NotNull @Amount BigDecimal perExtraKg,
        @NotNull @Amount BigDecimal perDistanceStep,
        @Positive int distanceStepKm,
        @NotNull @Amount BigDecimal homeDelivery,
        @NotNull @Amount BigDecimal homeCollection,
        @NotNull @Amount BigDecimal warehouseCancelFee
) {
}
