package com.TrackFlow.network.dtos.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateAgencyRequest(
        @NotNull @Size(max = 30) @Pattern(regexp = "[A-Z0-9]+(-[A-Z0-9]+)*", message = "must use capital letters, digits and hyphens") String code,
        @NotBlank @Size(max = 100) String name,
        @NotBlank String cityCode,
        @NotBlank @Size(max = 255) String address,
        @NotNull @Pattern(regexp = "\\+[1-9][0-9]{7,14}", message = "must be an international number such as +212500000001") String phone
) {
}
