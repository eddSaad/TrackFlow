package com.TrackFlow.tracking.configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "TrackFlow - Tracking Service API",
        version = "v1",
        description = "Shipment tracking, tracking event management, and delivery history retrieval"
    )
)
public class OpenApiConfig {}