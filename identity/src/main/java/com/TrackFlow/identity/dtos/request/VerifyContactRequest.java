package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.dtos.clients.noification.ContactChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record VerifyContactRequest(
        @NotNull UUID registrationId,
        @NotNull ContactChannel channel,
        @NotBlank String value
) {}