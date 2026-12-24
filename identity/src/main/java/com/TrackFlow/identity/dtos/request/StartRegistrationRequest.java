package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.utils.IdNumbers;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StartRegistrationRequest(
        @NotNull IdType idType,
        @NotBlank @Size(max = 30) String idNumber
) {
    public StartRegistrationRequest {
        idNumber = IdNumbers.normalize(idNumber);
    }
}
