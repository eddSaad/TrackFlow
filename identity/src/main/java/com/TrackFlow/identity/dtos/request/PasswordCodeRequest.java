package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.utils.Emails;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record PasswordCodeRequest(
        @NotBlank @Email String email
) {
    public PasswordCodeRequest {
        email = Emails.normalize(email);
    }
}
