package com.TrackFlow.identity.clients;

import com.TrackFlow.identity.dtos.request.SendOtpRequest;
import com.TrackFlow.identity.entities.enums.ContactChannel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotificationClient {

    private final RestClient restClient;

    public NotificationClient(@Qualifier("notificationRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public void sendOtp(ContactChannel channel, String recipient, String code) {
        restClient.post()
                .uri("/v1/api/notification/otp")
                .body(new SendOtpRequest(channel, recipient, code))
                .retrieve()
                .toBodilessEntity();
    }
}