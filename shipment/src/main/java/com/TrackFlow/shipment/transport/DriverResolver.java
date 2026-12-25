package com.TrackFlow.shipment.transport;

import com.TrackFlow.shipment.clients.IdentityClient;
import com.TrackFlow.shipment.dtos.clients.DriverResponse;
import com.TrackFlow.shipment.entities.Driver;
import com.TrackFlow.shipment.entities.enums.DriverType;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidDriverException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Finds an active driver in the identity service, in the city of the logged-in dispatcher. */
@Component
@RequiredArgsConstructor
public class DriverResolver {

    private final IdentityClient identityClient;

    @Retryable(includes = FeignException.ServiceUnavailable.class, maxRetries = 2, delay = 500)
    public Driver resolve(UUID driverId, Set<DriverType> types) {
        return identityClient.getDrivers().stream()
                .filter(driver -> driver.id().equals(driverId) && types.contains(driver.driverType()))
                .findFirst()
                .map(DriverResponse::toDriver)
                .orElseThrow(() -> new InvalidDriverException(
                        "The driver must be an active driver of your city, of the type "
                                + types.stream().map(DriverType::name).sorted().collect(Collectors.joining(" or "))));
    }
}
