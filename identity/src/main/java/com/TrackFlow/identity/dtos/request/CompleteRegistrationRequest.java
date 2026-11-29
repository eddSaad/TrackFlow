package com.TrackFlow.identity.dtos.request;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.UUID;

public record CompleteRegistrationRequest(
        @NotNull UUID registrationId,
        @NotBlank @Size(min = 8, max = 72) String password,
        @Past LocalDate birthday,
        @Size(max = 100) String address,
        @Email String email
) {}