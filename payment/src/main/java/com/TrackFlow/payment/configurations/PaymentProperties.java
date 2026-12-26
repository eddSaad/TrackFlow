package com.TrackFlow.payment.configurations;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.ZoneId;

@Validated
@ConfigurationProperties("payment")
public record PaymentProperties(@NotNull ZoneId timeZone) {
}
