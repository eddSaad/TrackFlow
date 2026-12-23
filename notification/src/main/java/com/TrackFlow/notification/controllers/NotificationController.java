package com.TrackFlow.notification.controllers;

import com.TrackFlow.notification.dtos.request.SendInvitationRequest;
import com.TrackFlow.notification.dtos.request.SendOtpRequest;
import com.TrackFlow.notification.dtos.request.SendPasswordCodeRequest;
import com.TrackFlow.notification.services.AccountNotificationService;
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
    private final AccountNotificationService accountNotificationService;
    private final Environment environment;
    @PostMapping("/otp")
    public ResponseEntity<Void> sendOtp(@Valid @RequestBody SendOtpRequest request) {
        String port = environment.getProperty("local.server.port");
        log.info("OTP request handled by notification instance on port {}", port);
        otpNotificationService.sendOtp(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/invitation")
    public ResponseEntity<Void> sendInvitation(@Valid @RequestBody SendInvitationRequest request) {
        accountNotificationService.sendInvitation(request);
        log.info("Invitation sent");
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password-code")
    public ResponseEntity<Void> sendPasswordCode(@Valid @RequestBody SendPasswordCodeRequest request) {
        accountNotificationService.sendPasswordCode(request);
        log.info("Password code sent");
        return ResponseEntity.noContent().build();
    }
}
