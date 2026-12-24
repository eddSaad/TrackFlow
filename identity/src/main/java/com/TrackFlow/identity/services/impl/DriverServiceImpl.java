package com.TrackFlow.identity.services.impl;

import com.TrackFlow.identity.dtos.response.DriverResponse;
import com.TrackFlow.identity.entities.enums.DriverType;
import com.TrackFlow.identity.repositories.UserRepository;
import com.TrackFlow.identity.services.DriverService;
import com.TrackFlow.identity.services.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DriverServiceImpl implements DriverService {

    private final UserRepository userRepository;
    private final JwtService jwtService;

    // The city of the token and not of the account: shipment, which receives the same token, uses it too
    @Override
    @PreAuthorize("hasRole('DISPATCHER')")
    public List<DriverResponse> findActiveDrivers(String token, DriverType type) {
        Set<DriverType> types = type == null ? EnumSet.allOf(DriverType.class) : EnumSet.of(type);
        return userRepository.findActiveDrivers(jwtService.extractCityCode(token), types);
    }
}
