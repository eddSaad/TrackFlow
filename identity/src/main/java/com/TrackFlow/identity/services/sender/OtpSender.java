package com.TrackFlow.identity.services.sender;

import com.TrackFlow.identity.dtos.clients.noification.SendOtpRequest;
import com.TrackFlow.identity.feign.NotificationClient;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OtpSender {

    private final NotificationClient notificationClient;

    @Retryable(
            retryFor = FeignException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 2000)
    )
    public void send(SendOtpRequest request) {
        notificationClient.sendOtp(request);
    }
}