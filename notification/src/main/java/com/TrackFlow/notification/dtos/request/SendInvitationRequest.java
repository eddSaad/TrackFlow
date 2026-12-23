package com.TrackFlow.notification.dtos.request;

import jakarta.validation.constraints.NotBlank;

public record SendInvitationRequest(@NotBlank String recipient, @NotBlank String firstName) {}
