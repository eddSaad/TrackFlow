package com.TrackFlow.identity.dtos.response;

import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.DriverType;
import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.entities.enums.Role;

import java.util.UUID;

public record StaffResponse(
        UUID id,
        String firstName,
        String lastName,
        IdType idType,
        String idNumber,
        String email,
        String phone,
        Role role,
        UUID agencyId,
        String cityCode,
        DriverType driverType,
        boolean active,
        boolean activated
) {
    public static StaffResponse from(User user) {
        return new StaffResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getIdType(),
                user.getIdNumber(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getRole(),
                user.getAgencyId(),
                user.getCityCode(),
                user.getDriverType(),
                user.isEnabled(),
                user.isActivated()
        );
    }
}
