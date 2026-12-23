package com.TrackFlow.identity.services.impl;

import com.TrackFlow.identity.dtos.clients.network.AgencyResponse;
import com.TrackFlow.identity.entities.enums.DriverType;
import com.TrackFlow.identity.entities.enums.Role;
import com.TrackFlow.identity.exceptions.exceptions.InvalidStaffDataException;
import com.TrackFlow.identity.feign.NetworkClient;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Checks where an employee works, with the rules of his role and the data of the network service. */
@Component
@RequiredArgsConstructor
public class StaffAssignmentResolver {

    private final NetworkClient networkClient;

    public StaffAssignment resolve(Role role, UUID agencyId, String cityCode, DriverType driverType) {
        boolean agent = role == Role.AGENT;
        boolean driver = role == Role.DELIVERY_PERSON;
        checkPresence("agencyId", agencyId, agent, role);
        checkPresence("cityCode", cityCode, driver || role == Role.DISPATCHER, role);
        checkPresence("driverType", driverType, driver, role);

        if (agent) {
            return new StaffAssignment(agencyId, findActiveAgency(agencyId).cityCode(), null);
        }
        if (cityCode != null) {
            checkCity(cityCode);
        }
        return new StaffAssignment(null, cityCode, driverType);
    }

    private void checkPresence(String field, Object value, boolean expected, Role role) {
        if (expected && value == null) {
            throw new InvalidStaffDataException(field + " is required for the role " + role);
        }
        if (!expected && value != null) {
            throw new InvalidStaffDataException(field + " is not allowed for the role " + role);
        }
    }

    private AgencyResponse findActiveAgency(UUID agencyId) {
        try {
            AgencyResponse agency = networkClient.getAgency(agencyId);
            if (!agency.active()) {
                throw new InvalidStaffDataException("Agency is not active: " + agencyId);
            }
            return agency;
        } catch (FeignException.NotFound e) {
            throw new InvalidStaffDataException("Unknown agency: " + agencyId);
        }
    }

    private void checkCity(String cityCode) {
        try {
            networkClient.getCity(cityCode);
        } catch (FeignException.NotFound e) {
            throw new InvalidStaffDataException("Unknown city: " + cityCode);
        }
    }

    public record StaffAssignment(UUID agencyId, String cityCode, DriverType driverType) {
    }
}
