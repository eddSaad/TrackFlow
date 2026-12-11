package com.TrackFlow.notification.controllers;

import com.TrackFlow.notification.dtos.request.SendOtpRequest;
import com.TrackFlow.notification.services.OtpNotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/api/notification")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final OtpNotificationService otpNotificationService;
    private final Environment environment;
    @PostMapping("/otp")
    public ResponseEntity<Void> sendOtp(@Valid @RequestBody SendOtpRequest request) {
        String port = environment.getProperty("local.server.port");
        log.info("OTP request handled by notification instance on port {}", port);
        otpNotificationService.sendOtp(request);
        return ResponseEntity.noContent().build();
    }
}