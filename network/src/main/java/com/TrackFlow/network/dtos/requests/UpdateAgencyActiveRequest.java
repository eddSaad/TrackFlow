package com.TrackFlow.network.dtos.requests;

import jakarta.validation.constraints.NotNull;

public record UpdateAgencyActiveRequest(@NotNull Boolean active) {
}
