package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.entities.enums.DriverType;
import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.entities.enums.Role;
import com.TrackFlow.identity.utils.Emails;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateStaffRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotNull IdType idType,
        @NotBlank @Size(max = 30) String idNumber,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{8,15}$") String phone,
        @NotNull Role role,
        UUID agencyId,
        @Pattern(regexp = "[A-Z0-9]+(-[A-Z0-9]+)*") @Size(max = 10) String cityCode,
        DriverType driverType
) {
    public CreateStaffRequest {
        email = Emails.normalize(email);
    }
}
