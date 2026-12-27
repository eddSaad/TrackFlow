package com.TrackFlow.notification.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Creates the tokens that this service uses to call the other services. */
@Component
@RequiredArgsConstructor
public class ServiceTokenIssuer {

    private static final Duration LIFETIME = Duration.ofMinutes(5);

    private final JwtEncoder jwtEncoder;

    public String issue() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("notification-service")
                .claim("roles", List.of("SERVICE"))
                .issuedAt(now)
                .expiresAt(now.plus(LIFETIME))
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }
}
