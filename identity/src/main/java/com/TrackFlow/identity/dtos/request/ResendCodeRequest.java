package com.TrackFlow.identity.dtos.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ResendCodeRequest(
        @NotNull UUID registrationId
) {}