package com.TrackFlow.identity.dtos.clients.noification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SendOtpRequest(
        @NotNull ContactChannel channel,
        @NotBlank String recipient,
        @NotBlank String code
) {}