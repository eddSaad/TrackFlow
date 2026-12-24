package com.TrackFlow.identity.services;

import com.TrackFlow.identity.dtos.response.DriverResponse;
import com.TrackFlow.identity.entities.enums.DriverType;

import java.util.List;

public interface DriverService {

    /** The type is optional. The city is read in the token. */
    List<DriverResponse> findActiveDrivers(String token, DriverType type);
}
