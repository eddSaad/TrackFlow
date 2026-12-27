package com.TrackFlow.notification.configuration;

import com.TrackFlow.notification.security.ServiceTokenIssuer;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;

/** Without @Configuration, so that only the clients that name it use it. */
public class ServiceTokenFeignConfig {

    @Bean
    RequestInterceptor serviceTokenInterceptor(ServiceTokenIssuer tokenIssuer) {
        return template -> template.header("Authorization", "Bearer " + tokenIssuer.issue());
    }
}
