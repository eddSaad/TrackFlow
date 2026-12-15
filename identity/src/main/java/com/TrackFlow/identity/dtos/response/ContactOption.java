package com.TrackFlow.identity.dtos.response;

import com.TrackFlow.identity.dtos.clients.noification.ContactChannel;

public record ContactOption(ContactChannel channel, String masked) {}