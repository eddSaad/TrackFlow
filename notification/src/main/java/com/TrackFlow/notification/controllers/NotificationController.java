package com.TrackFlow.notification.controllers;

import com.TrackFlow.notification.dtos.request.SendOtpRequest;
import com.TrackFlow.notification.services.OtpNotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/api/notification")
@RequiredArgsConstructor
public class NotificationController {

    private final OtpNotificationService otpNotificationService;

    @PostMapping("/otp")
    public ResponseEntity<Void> sendOtp(@Valid @RequestBody SendOtpRequest request) {
        otpNotificationService.sendOtp(request);
        return ResponseEntity.noContent().build();
    }
}