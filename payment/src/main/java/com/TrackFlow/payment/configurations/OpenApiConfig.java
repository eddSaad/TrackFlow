package com.TrackFlow.payment.configurations;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "TrackFlow - Payment Service API",
        version = "v1",
        description = "Cash received and given back at the agencies"
    )
)
public class OpenApiConfig {}
