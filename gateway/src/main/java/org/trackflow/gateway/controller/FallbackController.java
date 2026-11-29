package org.trackflow.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @RequestMapping("/shipment")
    public ResponseEntity<Map<String, String>> shipmentFallback() {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "service", "Shipment Service",
                        "message", "Shipment Service is temporarily unavailable. Please try again later."
                ));
    }

    @RequestMapping("/tracking")
    public ResponseEntity<Map<String, String>> trackingFallback() {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "service", "Tracking Service",
                        "message", "Tracking Service is temporarily unavailable. Please try again later."
                ));
    }
}