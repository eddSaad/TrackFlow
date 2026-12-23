package com.TrackFlow.identity.services.impl;

import com.TrackFlow.identity.dtos.request.LoginRequest;
import com.TrackFlow.identity.dtos.response.LoginResponse;
import com.TrackFlow.identity.entities.CustomUserDetails;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.services.AuthService;
import com.TrackFlow.identity.services.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Override
    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        User user = ((CustomUserDetails) authentication.getPrincipal()).getUser();

        String token = jwtService.generateToken(user);
        log.info("User logged in: {}", user.getId());
        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getExpirationInSeconds(),
                jwtService.extractExpirationInstant(token)
        );
    }
}
