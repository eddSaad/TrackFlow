package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.clients.NetworkClient;
import com.TrackFlow.shipment.dtos.clients.AgencyResponse;
import com.TrackFlow.shipment.entities.AgencySnapshot;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidShipmentException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/** Checks the two agencies in the network service and measures the distance between them. */
@Component
@RequiredArgsConstructor
public class RouteResolver {

    private final NetworkClient networkClient;

    @Retryable(includes = FeignException.ServiceUnavailable.class, maxRetries = 2, delay = 500)
    public Route resolve(UUID originAgencyId, UUID destinationAgencyId) {
        AgencySnapshot origin = findActiveAgency(originAgencyId)
                .orElseThrow(() -> new ShipmentConflictException("Your agency is not active"));
        AgencySnapshot destination = findActiveAgency(destinationAgencyId)
                .orElseThrow(() -> new InvalidShipmentException("The destination agency is unknown or not active"));
        int distanceKm = networkClient.getDistance(origin.cityCode(), destination.cityCode()).km();
        return new Route(origin, destination, distanceKm);
    }

    private Optional<AgencySnapshot> findActiveAgency(UUID agencyId) {
        try {
            return Optional.of(networkClient.getAgency(agencyId))
                    .filter(AgencyResponse::active)
                    .map(AgencyResponse::toSnapshot);
        } catch (FeignException.NotFound e) {
            return Optional.empty();
        }
    }

    public record Route(AgencySnapshot origin, AgencySnapshot destination, int distanceKm) {
    }
}
