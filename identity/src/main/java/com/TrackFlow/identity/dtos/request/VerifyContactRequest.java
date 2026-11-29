package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.entities.enums.ContactChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record VerifyContactRequest(
        @NotNull UUID registrationId,
        @NotNull ContactChannel channel,
        @NotBlank String value
) {}