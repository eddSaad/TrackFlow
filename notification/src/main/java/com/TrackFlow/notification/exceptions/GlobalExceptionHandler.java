package com.TrackFlow.notification.exceptions;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidRecipientException.class)
    public ResponseEntity<Void> handleInvalidRecipient() {
        return ResponseEntity.badRequest().build();
    }

    @ExceptionHandler({ChannelUnavailableException.class, NotificationDeliveryException.class})
    public ResponseEntity<Void> handleUnavailable(RuntimeException ex) {
        log.error("Notification failed: {}", ex.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
    }
}