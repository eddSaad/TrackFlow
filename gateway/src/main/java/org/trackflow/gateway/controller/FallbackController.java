package com.TrackFlow.gateway.controllers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping(value = "/fallback", produces = MediaType.APPLICATION_JSON_VALUE)
public class FallbackController {

    private static final Logger log = LoggerFactory.getLogger(FallbackController.class);

    @RequestMapping("/shipment")
    public Mono<ResponseEntity<Map<String, String>>> shipmentFallback() {
        return unavailable("shipment");
    }

    @RequestMapping("/tracking")
    public Mono<ResponseEntity<Map<String, String>>> trackingFallback() {
        return unavailable("tracking");
    }

    @RequestMapping("/identity")
    public Mono<ResponseEntity<Map<String, String>>> identityFallback() {
        return unavailable("identity");
    }

    private Mono<ResponseEntity<Map<String, String>>> unavailable(String service) {
        log.warn("Fallback triggered for service '{}'", service);
        return Mono.just(ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "service", service,
                        "message", "The " + service + " service is temporarily unavailable. Please try again later."
                )));
    }
}