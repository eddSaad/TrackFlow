package com.TrackFlow.identity.dtos.request;

import com.TrackFlow.identity.entities.enums.ContactChannel;

public record SendOtpRequest(
        ContactChannel channel,
        String recipient,
        String code
) {}