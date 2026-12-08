package com.TrackFlow.identity.configuration;

import com.TrackFlow.identity.services.JwtService;
import feign.RequestInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;

public class NotificationFeignConfig {

    @Bean
    public RequestInterceptor notificationAuthInterceptor(
            JwtService jwtService) {

        return requestTemplate -> {
            String token = jwtService.generateServiceToken("identity-service");

            requestTemplate.header(
                    "Authorization",
                    "Bearer " + token
            );
        };
    }
}