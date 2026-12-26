package com.TrackFlow.payment.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Reads who is logged in from the claims of the JWT. */
@Component
public class CurrentUser {

    public Agent agent() {
        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return new Agent(
                requiredClaim(jwt, "userId", "Missing userId claim, log in again"),
                requiredClaim(jwt, "agencyId", "No agency is assigned to your account"));
    }

    private static UUID requiredClaim(Jwt jwt, String name, String messageWhenMissing) {
        String value = jwt.getClaimAsString(name);
        if (value == null) {
            throw new AccessDeniedException(messageWhenMissing);
        }
        return UUID.fromString(value);
    }
}
