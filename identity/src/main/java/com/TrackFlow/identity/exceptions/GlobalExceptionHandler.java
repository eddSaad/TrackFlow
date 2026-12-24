package com.TrackFlow.identity.exceptions;

import com.TrackFlow.identity.exceptions.exceptions.EmailRequiredException;
import com.TrackFlow.identity.exceptions.exceptions.InvalidStaffDataException;
import com.TrackFlow.identity.exceptions.exceptions.StaffConflictException;
import com.TrackFlow.identity.exceptions.exceptions.StaffNotFoundException;
import com.TrackFlow.identity.exceptions.exceptions.TooManyRequestsException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import com.TrackFlow.identity.dtos.exceptions.ExceptionDTO;
import com.TrackFlow.identity.exceptions.exceptions.*;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import io.jsonwebtoken.JwtException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import feign.FeignException;
import feign.RetryableException;
import org.springframework.security.access.AccessDeniedException;
import java.time.Instant;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private ResponseEntity<ExceptionDTO> buildResponse(
            HttpStatus status,
            String message
    ) {
        return ResponseEntity.status(status)
                .body(new ExceptionDTO(
                        Instant.now(),
                        status.value(),
                        status.getReasonPhrase(),
                        message
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ExceptionDTO> handleValidation(
            MethodArgumentNotValidException ex) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));

        return buildResponse(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ExceptionDTO> handleUnreadableMessage(
            HttpMessageNotReadableException ex) {

        return buildResponse(HttpStatus.BAD_REQUEST,
                "Malformed or unreadable request body");
    }

    @ExceptionHandler(InvalidCodeException.class)
    public ResponseEntity<ExceptionDTO> handleInvalidCode(InvalidCodeException ex) {
        return refuse(HttpStatus.BAD_REQUEST,
                ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ExceptionDTO> handleAccessDenied(AccessDeniedException ex) {
        return buildResponse(HttpStatus.FORBIDDEN, "Access denied");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ExceptionDTO> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex) {

        return buildResponse(HttpStatus.METHOD_NOT_ALLOWED,
                "HTTP method not supported");
    }

    @ExceptionHandler(InvalidRegistrationSessionException.class)
    public ResponseEntity<ExceptionDTO> handleInvalidSession(InvalidRegistrationSessionException ex) {
        return refuse(HttpStatus.BAD_REQUEST,
                ex.getMessage());
    }

    @ExceptionHandler(ContactVerificationFailedException.class)
    public ResponseEntity<ExceptionDTO> handleContactVerificationFailed(ContactVerificationFailedException ex) {
        return refuse(HttpStatus.BAD_REQUEST,
                ex.getMessage());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ExceptionDTO> handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException ex) {

        return buildResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Content type not supported");
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ExceptionDTO> handleEmailExists(
            EmailAlreadyExistsException ex) {

        return refuse(HttpStatus.CONFLICT, ex.getMessage());
    }



    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ExceptionDTO> handleAuthentication(AuthenticationException ex) {
        log.warn("Authentication failed: {}", ex.getMessage());
        return buildResponse(HttpStatus.UNAUTHORIZED, "Invalid credentials");
    }

    @ExceptionHandler(JwtException.class)
    public ResponseEntity<ExceptionDTO> handleJwt(JwtException ex) {
        // The message can contain a part of the token
        log.warn("Invalid JWT: {}", ex.getClass().getSimpleName());
        return buildResponse(HttpStatus.UNAUTHORIZED, "Invalid or expired token");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ExceptionDTO> handleNoResourceFound(NoResourceFoundException ex) {
        return buildResponse(HttpStatus.NOT_FOUND, "Resource not found");
    }

    @ExceptionHandler(CinAlreadyExistsException.class)
    public ResponseEntity<ExceptionDTO> handleCinExists(
            CinAlreadyExistsException ex) {

        return refuse(HttpStatus.CONFLICT, ex.getMessage());
    }


    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ExceptionDTO> handleFeign(FeignException ex) {
        int downstream = ex.status();

        // Pas de stacktrace, pas de body, pas de request (elle contient le code OTP)
        log.warn("Downstream call failed: status={}", downstream);

        if (ex instanceof RetryableException || downstream == -1 || downstream == 503) {
            return buildResponse(HttpStatus.SERVICE_UNAVAILABLE,
                    "A required service is temporarily unavailable. Please try again later.");
        }

        // 401/403 inclus : problème service-à-service, pas d'authentification du client
        return buildResponse(HttpStatus.BAD_GATEWAY,
                "A required service could not process the request.");
    }

    @ExceptionHandler(EmailMismatchException.class)
    public ResponseEntity<ExceptionDTO> handleEmailMismatch(EmailMismatchException ex) {
        return refuse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(InvalidStaffDataException.class)
    public ResponseEntity<ExceptionDTO> handleInvalidStaffData(InvalidStaffDataException ex) {
        return refuse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler({StaffNotFoundException.class, CustomerNotFoundException.class})
    public ResponseEntity<ExceptionDTO> handleNotFound(RuntimeException ex) {
        return refuse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler({StaffConflictException.class, EmailRequiredException.class, CustomerNameMismatchException.class})
    public ResponseEntity<ExceptionDTO> handleConflict(RuntimeException ex) {
        return refuse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ExceptionDTO> handleTooManyRequests(TooManyRequestsException ex) {
        return refuse(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
    }

    // Two simultaneous requests can both pass the duplicate check: the unique constraint refuses the second one.
    // The exception is not logged because its message can contain the refused values.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ExceptionDTO> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        return refuse(HttpStatus.CONFLICT, "Email or ID number already exists");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ExceptionDTO> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return buildResponse(HttpStatus.BAD_REQUEST, "Invalid value for parameter: " + ex.getName());
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ExceptionDTO> handleInvalidParameter(HandlerMethodValidationException ex) {
        String message = ex.getParameterValidationResults().stream()
                .map(result -> result.getMethodParameter().getParameterName() + ": "
                        + result.getResolvableErrors().getFirst().getDefaultMessage())
                .collect(Collectors.joining(", "));
        return buildResponse(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseEntity<ExceptionDTO> refuse(HttpStatus status, String message) {
        log.warn("Request refused: {}", message);
        return buildResponse(status, message);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ExceptionDTO> handleUnexpectedException(Exception ex) {

        log.error("Unhandled exception", ex);

        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred");
    }
}