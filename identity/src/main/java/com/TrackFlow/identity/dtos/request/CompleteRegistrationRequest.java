package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.utils.Emails;
import com.TrackFlow.identity.validation.ValidPassword;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.UUID;

public record CompleteRegistrationRequest(
        @NotNull UUID registrationId,
        @ValidPassword String password,
        @Past LocalDate birthday,
        @Size(max = 100) String address,
        @Email String email
) {
    public CompleteRegistrationRequest {
        email = Emails.normalize(email);
    }
}
