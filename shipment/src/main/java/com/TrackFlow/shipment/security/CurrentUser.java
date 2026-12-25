package com.TrackFlow.shipment.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Reads who is logged in from the claims of the JWT. */
@Component
public class CurrentUser {

    public Agent agent() {
        String agencyId = jwt().getClaimAsString("agencyId");
        return new Agent(
                UUID.fromString(requiredClaim("userId")),
                requiredClaim("name"),
                agencyId == null ? null : UUID.fromString(agencyId),
                jwt().getClaimAsString("cityCode"));
    }

    public Agent agentWithAgency() {
        Agent agent = agent();
        if (agent.agencyId() == null) {
            throw new AccessDeniedException("No agency is assigned to your account");
        }
        return agent;
    }

    public Dispatcher dispatcher() {
        return new Dispatcher(
                UUID.fromString(requiredClaim("userId")), requiredClaim("name"), requiredClaim("cityCode"));
    }

    public DeliveryPerson deliveryPerson() {
        return new DeliveryPerson(UUID.fromString(requiredClaim("userId")), requiredClaim("name"));
    }

    public UUID customerId() {
        return UUID.fromString(requiredClaim("customerId"));
    }

    private String requiredClaim(String name) {
        String value = jwt().getClaimAsString(name);
        if (value == null) {
            throw new AccessDeniedException("Missing " + name + " claim, log in again");
        }
        return value;
    }

    private Jwt jwt() {
        return (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
