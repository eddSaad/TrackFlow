package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.utils.Emails;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank
        @Email
        String email,

        @NotBlank
        String password
) {
    public LoginRequest {
        email = Emails.normalize(email);
    }
}
