package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.utils.IdNumbers;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CustomerSearchRequest(
        @NotNull IdType idType,
        @NotBlank @Size(max = 30) String idNumber
) {
    public CustomerSearchRequest {
        idNumber = IdNumbers.normalize(idNumber);
    }

    @Override
    public String toString() {
        return "CustomerSearchRequest[idType=" + idType + ", idNumber=***]";
    }
}
