package org.trackflow.gateway.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.retry.RetryException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GatewayExceptionHandler {

    @ExceptionHandler(RetryException.class)
    public ResponseEntity<Map<String, String>> handleRetryException(
            RetryException ex) {

        log.error("Service unavailable after retry exhaustion: {}",
                ex.getMessage());

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "status", "503",
                        "error", "Service Unavailable",
                        "message", "The requested service is currently unavailable"
                ));
    }
}