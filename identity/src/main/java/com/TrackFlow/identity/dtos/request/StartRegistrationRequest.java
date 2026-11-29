package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.entities.enums.IdType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StartRegistrationRequest(
        @NotNull IdType idType,
        @NotBlank @Size(max = 20) String idNumber
) {}