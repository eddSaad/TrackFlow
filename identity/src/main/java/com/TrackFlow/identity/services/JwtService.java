package com.TrackFlow.identity.services;

import com.TrackFlow.identity.entities.Customer;
import com.TrackFlow.identity.entities.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Component
public class JwtService {


    private final SecretKey key;
    private final long expirationMs;


    public JwtService( @Value("${jwt.secret}") String secret,
                       @Value("${jwt.expiration-ms:3600000}") long expirationMs){
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.expirationMs = expirationMs;
    }

    /** The claims without a value are left out of the token. */
    public String generateToken(User user) {
        Date now = new Date();
        Customer customer = user.getCustomer();
        return Jwts.builder()
                .subject(user.getEmail())
                .claim("roles", List.of(user.getRole().name()))
                .claim("name", user.getFirstName() + " " + user.getLastName())
                .claim("userId", user.getId().toString())
                .claim("customerId", customer == null ? null : customer.getId().toString())
                .claim("agencyId", user.getAgencyId() == null ? null : user.getAgencyId().toString())
                .claim("cityCode", user.getCityCode())
                .claim("driverType", user.getDriverType() == null ? null : user.getDriverType().name())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public String generateServiceToken(String serviceName) {
        Date now = new Date();
        return Jwts.builder()
                .subject(serviceName)
                .claim("roles", List.of("SERVICE"))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public String extractUsername(String token){
        return extractClaims(token).getSubject();
    }

    /** Null when the token has no city. */
    public String extractCityCode(String token) {
        return extractClaims(token).get("cityCode", String.class);
    }

    public boolean isTokenValid(String token, UserDetails userDetails){
        Claims claims = extractClaims(token);
        return claims.getSubject().equals(userDetails.getUsername())
                && claims.getExpiration().after(new Date());
    }

    public Instant extractExpirationInstant(String token) {
        return extractClaims(token).getExpiration().toInstant();
    }

    public long getExpirationInSeconds() {
        return expirationMs / 1000;
    }

    private Claims extractClaims(String token){
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
