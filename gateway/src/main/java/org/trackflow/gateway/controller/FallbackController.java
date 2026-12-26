package org.trackflow.gateway.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping(value = "/fallback", produces = MediaType.APPLICATION_JSON_VALUE)
public class FallbackController {

    private static final Logger log = LoggerFactory.getLogger(FallbackController.class);

    @RequestMapping("/shipment")
    public ResponseEntity<Map<String, String>> shipmentFallback() {
        return unavailable("shipment");
    }

    @RequestMapping("/tracking")
    public ResponseEntity<Map<String, String>> trackingFallback() {
        return unavailable("tracking");
    }

    @RequestMapping("/identity")
    public ResponseEntity<Map<String, String>> identityFallback() {
        return unavailable("identity");
    }

    @RequestMapping("/network")
    public ResponseEntity<Map<String, String>> networkFallback() {
        return unavailable("network");
    }

    @RequestMapping("/payment")
    public ResponseEntity<Map<String, String>> paymentFallback() {
        return unavailable("payment");
    }

    private ResponseEntity<Map<String, String>> unavailable(String service) {
        log.warn("Fallback triggered for service '{}'", service);
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "service", service,
                        "message", "The " + service + " service is temporarily unavailable. Please try again later."
                ));
    }
}