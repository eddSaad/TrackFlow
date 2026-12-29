package com.TrackFlow.shipment.pricing;

import com.TrackFlow.shipment.entities.Price;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
@RequiredArgsConstructor
public class PriceCalculator {

    private final PricingProperties properties;

    public Price calculate(int distanceKm, BigDecimal weightKg, DeliveryMode mode, boolean collectedAtHome) {
        return Price.of(
                properties.base(),
                distancePrice(distanceKm),
                extraWeightPrice(weightKg),
                mode == DeliveryMode.HOME ? properties.homeDelivery() : BigDecimal.ZERO,
                collectedAtHome ? properties.homeCollection() : BigDecimal.ZERO);
    }

    private BigDecimal distancePrice(int distanceKm) {
        int startedSteps = Math.ceilDiv(distanceKm, properties.distanceStepKm());
        return properties.perDistanceStep().multiply(BigDecimal.valueOf(startedSteps));
    }

    private BigDecimal extraWeightPrice(BigDecimal weightKg) {
        BigDecimal startedKg = weightKg.subtract(properties.includedWeightKg())
                .max(BigDecimal.ZERO)
                .setScale(0, RoundingMode.CEILING);
        return properties.perExtraKg().multiply(startedKg);
    }
}
