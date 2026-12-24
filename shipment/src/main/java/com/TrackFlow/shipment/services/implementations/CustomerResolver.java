package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.clients.IdentityClient;
import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import com.TrackFlow.shipment.dtos.entitiesDTO.CustomerDTO;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

/** Finds the sender in the identity service, or creates him. */
@Component
@RequiredArgsConstructor
public class CustomerResolver {

    private final IdentityClient identityClient;

    @Retryable(includes = FeignException.ServiceUnavailable.class, maxRetries = 2, delay = 500)
    public CustomerResponse resolve(CustomerDTO sender) {
        try {
            return identityClient.findOrCreateCustomer(sender);
        } catch (FeignException.Conflict e) {
            throw new ShipmentConflictException("This ID belongs to another name");
        }
    }
}
