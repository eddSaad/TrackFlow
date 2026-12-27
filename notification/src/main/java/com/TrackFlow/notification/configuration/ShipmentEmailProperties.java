package com.TrackFlow.notification.configuration;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.ZoneId;

@Validated
@ConfigurationProperties("notification.shipment-emails")
public record ShipmentEmailProperties(
        @NotNull Duration maxAge,
        @NotNull Duration retryInterval,
        @NotNull ZoneId timeZone
) {
}
