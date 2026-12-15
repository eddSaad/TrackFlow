package com.TrackFlow.identity.feign;

import com.TrackFlow.identity.configuration.NotificationFeignConfig;
import com.TrackFlow.identity.dtos.clients.noification.SendOtpRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notification", configuration = NotificationFeignConfig.class)
public interface NotificationClient {

    @PostMapping("/v1/api/notification/otp")
    public ResponseEntity<Void> sendOtp(@RequestBody SendOtpRequest request);
}