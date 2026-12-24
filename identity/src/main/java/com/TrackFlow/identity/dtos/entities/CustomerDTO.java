package com.TrackFlow.identity.dtos.entities;

import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.utils.Emails;
import com.TrackFlow.identity.utils.IdNumbers;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerDTO(
        @NotNull IdType idType,
        @NotBlank @Size(max=30) String idNumber,
        @NotBlank @Size(max=100) String firstName,
        @NotBlank @Size(max=100) String lastName,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{8,15}$") String phone,
        @Email @Size(max = 255) String email
        // Note: verification will happen in customer service
) {
    public CustomerDTO {
        idNumber = IdNumbers.normalize(idNumber);
        email = Emails.normalize(email);
    }

    @Override
    public String toString() {
        return "CustomerDTO[idType=" + idType + ", idNumber=***]";
    }
}
