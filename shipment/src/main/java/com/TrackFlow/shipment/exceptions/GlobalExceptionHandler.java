package com.TrackFlow.shipment.exceptions;

import com.TrackFlow.shipment.dtos.exceptions.CollectionConflictDTO;
import com.TrackFlow.shipment.dtos.exceptions.ExceptionDTO;
import com.TrackFlow.shipment.dtos.exceptions.ParcelConflictDTO;
import com.TrackFlow.shipment.dtos.exceptions.WrongAmountDTO;
import com.TrackFlow.shipment.exceptions.exceptons.CollectionConflictException;
import com.TrackFlow.shipment.exceptions.exceptons.CollectionNotFoundException;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidDriverException;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidPeriodException;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidShipmentException;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidStatusTransitionException;
import com.TrackFlow.shipment.exceptions.exceptons.ParcelConflictException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.exceptions.exceptons.TransportNotFoundException;
import com.TrackFlow.shipment.exceptions.exceptons.WrongAmountException;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.util.StringUtils;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ExceptionDTO> handleMessageNotReadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ExceptionDTO(Instant.now(), "Malformed or unreadable request body"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ExceptionDTO> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ExceptionDTO(Instant.now(), message));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ExceptionDTO> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(new ExceptionDTO(Instant.now(), "HTTP method not supported for this endpoint"));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ExceptionDTO> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(new ExceptionDTO(Instant.now(), "Content type not supported, use application/json"));
    }

    @ExceptionHandler({ShipmentNotFoundException.class, TransportNotFoundException.class,
            CollectionNotFoundException.class})
    public ResponseEntity<ExceptionDTO> handleNotFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ExceptionDTO(Instant.now(), ex.getMessage()));
    }

    @ExceptionHandler({InvalidShipmentException.class, InvalidDriverException.class, InvalidPeriodException.class})
    public ResponseEntity<ExceptionDTO> handleInvalidRequest(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ExceptionDTO(Instant.now(), ex.getMessage()));
    }

    @ExceptionHandler({InvalidStatusTransitionException.class, ShipmentConflictException.class})
    public ResponseEntity<ExceptionDTO> handleConflict(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ExceptionDTO(Instant.now(), ex.getMessage()));
    }

    @ExceptionHandler(ParcelConflictException.class)
    public ResponseEntity<ParcelConflictDTO> handleParcelConflict(ParcelConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ParcelConflictDTO(Instant.now(), ex.getMessage(), ex.getTrackingNumbers()));
    }

    @ExceptionHandler(CollectionConflictException.class)
    public ResponseEntity<CollectionConflictDTO> handleCollectionConflict(CollectionConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new CollectionConflictDTO(Instant.now(), ex.getMessage(), ex.getCollectionIds()));
    }

    @ExceptionHandler(WrongAmountException.class)
    public ResponseEntity<WrongAmountDTO> handleWrongAmount(WrongAmountException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new WrongAmountDTO(Instant.now(), ex.getMessage(), ex.getExpectedAmount()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ExceptionDTO> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ExceptionDTO(Instant.now(), "Invalid value for parameter: " + ex.getName()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ExceptionDTO> handleMissingParameter(MissingServletRequestParameterException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ExceptionDTO(Instant.now(), "Missing parameter: " + ex.getParameterName()));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ExceptionDTO> handleInvalidParameter(HandlerMethodValidationException ex) {
        String message = ex.getParameterValidationResults().stream()
                .map(result -> result.getMethodParameter().getParameterName() + ": "
                        + result.getResolvableErrors().getFirst().getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ExceptionDTO(Instant.now(), message));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ExceptionDTO> handleNoResourceFound(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ExceptionDTO(Instant.now(), "Endpoint not found"));
    }

    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<ExceptionDTO> handleAuthorizationDenied(AuthorizationDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ExceptionDTO(Instant.now(), "Access denied"));
    }

    // The exception is not logged because its message can contain the refused values
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ExceptionDTO> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        log.warn("Request refused by a database constraint");
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ExceptionDTO(Instant.now(), "Database constraint violation"));
    }

    // Another request changed the same data first, or the database refused to wait for it
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<ExceptionDTO> handleConcurrentChange(ConcurrencyFailureException ex) {
        log.warn("Concurrent modification: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ExceptionDTO(Instant.now(), "Shipment was modified by another user"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ExceptionDTO> handleAccessDenied(AccessDeniedException ex){
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ExceptionDTO(Instant.now(), ex.getMessage()));
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ExceptionDTO> handleFeign(FeignException ex) {
        String service = StringUtils.capitalize(ex.request().requestTemplate().feignTarget().name()) + " service";
        log.warn("{} call failed with status {}", service, ex.status());

        // Feign reports a negative status when no HTTP response was received
        boolean unavailable = ex.status() < 0 || ex.status() == HttpStatus.SERVICE_UNAVAILABLE.value();
        if (unavailable) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ExceptionDTO(Instant.now(), service + " unavailable"));
        }
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ExceptionDTO(Instant.now(), service + " call failed"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ExceptionDTO> handleException(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ExceptionDTO(Instant.now(), "Unknown error"));
    }
}