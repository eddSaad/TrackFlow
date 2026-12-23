package com.TrackFlow.identity.dtos.request;

import jakarta.validation.constraints.NotNull;

public record UpdateStaffActiveRequest(@NotNull Boolean active) {}
