package com.TrackFlow.identity.feign;

import com.TrackFlow.identity.configuration.ServiceTokenFeignConfig;
import com.TrackFlow.identity.dtos.clients.noification.SendInvitationRequest;
import com.TrackFlow.identity.dtos.clients.noification.SendOtpRequest;
import com.TrackFlow.identity.dtos.clients.noification.SendPasswordCodeRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notification", configuration = ServiceTokenFeignConfig.class)
public interface NotificationClient {

    @PostMapping("/v1/api/notification/otp")
    ResponseEntity<Void> sendOtp(@RequestBody SendOtpRequest request);

    @PostMapping("/v1/api/notification/invitation")
    ResponseEntity<Void> sendInvitation(@RequestBody SendInvitationRequest request);

    @PostMapping("/v1/api/notification/password-code")
    ResponseEntity<Void> sendPasswordCode(@RequestBody SendPasswordCodeRequest request);
}
