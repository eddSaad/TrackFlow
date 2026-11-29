package com.TrackFlow.identity.dtos.response;

import com.TrackFlow.identity.entities.enums.ContactChannel;

public record ContactOption(ContactChannel channel, String masked) {}