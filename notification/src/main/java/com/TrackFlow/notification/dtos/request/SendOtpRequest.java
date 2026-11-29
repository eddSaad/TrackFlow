package com.TrackFlow.notification.dtos.request;

import com.TrackFlow.notification.entities.ContactChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SendOtpRequest(
        @NotNull ContactChannel channel,
        @NotBlank String recipient,
        @NotBlank String code
) {}