package com.TrackFlow.shipment.homes;

import com.TrackFlow.shipment.entities.enums.DriverType;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.Map;

/** Rules of the home deliveries. Only the types of driver with a maximum weight deliver at home. */
@Validated
@ConfigurationProperties("shipment.homes")
public record HomeDeliveryProperties(
        @Positive int maxTries,
        @NotEmpty Map<DriverType, @Positive BigDecimal> maxWeightKg
) {

    public boolean isTooHeavy(BigDecimal weightKg, DriverType type) {
        return weightKg.compareTo(maxWeightKg.get(type)) > 0;
    }
}
