package com.TrackFlow.identity.dtos.clients.network;

import java.util.UUID;

public record AgencyResponse(UUID id, String cityCode, boolean active) {}
