package com.TrackFlow.network.configurations;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "TrackFlow - Network Service API",
        version = "v1",
        description = "Regions, cities, warehouses and agencies"
    )
)
public class OpenApiConfig {}
