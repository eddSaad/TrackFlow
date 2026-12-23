package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.utils.Emails;
import com.TrackFlow.identity.validation.ValidPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ResetPasswordRequest(
        @NotBlank @Email String email,
        @NotNull @Pattern(regexp = "\\d{6}") String code,
        @ValidPassword String newPassword
) {
    public ResetPasswordRequest {
        email = Emails.normalize(email);
    }
}
