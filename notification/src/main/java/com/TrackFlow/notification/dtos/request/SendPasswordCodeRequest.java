package com.TrackFlow.notification.dtos.request;

import jakarta.validation.constraints.NotBlank;

public record SendPasswordCodeRequest(@NotBlank String recipient, @NotBlank String code) {}
