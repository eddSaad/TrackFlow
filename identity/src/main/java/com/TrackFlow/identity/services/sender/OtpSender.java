package com.TrackFlow.identity.services.sender;

import com.TrackFlow.identity.dtos.clients.noification.SendOtpRequest;
import com.TrackFlow.identity.feign.NotificationClient;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.resilience.annotation.Retryable;

@Service
@RequiredArgsConstructor
public class OtpSender {

    private final NotificationClient notificationClient;

    @Retryable(includes = FeignException.class, maxRetries = 2, delay = 2000)
    public void send(SendOtpRequest request) {
        notificationClient.sendOtp(request);
    }
}