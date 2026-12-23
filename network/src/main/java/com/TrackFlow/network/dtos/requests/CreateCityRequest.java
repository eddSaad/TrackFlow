package com.TrackFlow.network.dtos.requests;

import jakarta.validation.constraints.*;

public record CreateCityRequest(
        @NotNull @Size(max = 10) @Pattern(regexp = "[A-Z0-9]+(-[A-Z0-9]+)*", message = "must use capital letters, digits and hyphens") String code,
        @NotBlank @Size(max = 100) String nameFr,
        @NotBlank @Size(max = 100) String nameAr,
        @NotBlank String regionCode,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude
) {
}
