package com.TrackFlow.identity.controllers;

import com.TrackFlow.identity.dtos.request.*;
import com.TrackFlow.identity.dtos.response.RegisterResponse;
import com.TrackFlow.identity.dtos.response.StartRegistrationResponse;
import com.TrackFlow.identity.services.RegistrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/api/auth/registration")
@RequiredArgsConstructor
@Tag(name = "Registration", description = "customer registration")
public class RegistrationController {

    private final RegistrationService registrationService;

    @Operation(
            summary = "Start customer registration",
            description = "Looks up a customer by ID type and ID number among customers who do not yet have a user account. "
                    + "If found, opens a registration session (valid 15 minutes) and returns its ID with the masked "
                    + "contact options (email only) available for verification. "
                    + "If no eligible customer is found, returns customerFound=false with no session and no contact options. "
                    + "If the customer has no email, returns customerFound=true with no session and no contact options."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Lookup processed. Session created if the customer is eligible; otherwise not-found payload",
                    content = @Content(schema = @Schema(implementation = StartRegistrationResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "429", description = "Too many sessions for this customer", content = @Content)
    })
    @PostMapping("/start")
    public ResponseEntity<StartRegistrationResponse> start(
            @Valid @RequestBody StartRegistrationRequest request) {
        return ResponseEntity.ok(registrationService.startRegistration(request));
    }

    @Operation(
            summary = "Verify contact and send code",
            description = "Checks that the submitted email matches the customer's email on file for an "
                    + "active registration session. If it matches, sends a 6-digit one-time code to it "
                    + "(valid 5 minutes) and moves the session to CONTACT_VERIFIED."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Contact verified, code sent"),
            @ApiResponse(responseCode = "400", description = "Invalid request body, or contact does not match", content = @Content),
            @ApiResponse(responseCode = "410", description = "Session invalid or expired", content = @Content)
    })
    @PostMapping("/verify-contact")
    public ResponseEntity<Void> verifyContact(
            @Valid @RequestBody VerifyContactRequest request) {
        registrationService.verifyContact(request);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Verify one-time code",
            description = "Validates the one-time code sent to the verified contact. "
                    + "On success, the code is cleared and the session moves to CODE_VERIFIED."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Code verified", content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid request body, or invalid or expired code", content = @Content),
            @ApiResponse(responseCode = "410", description = "Session invalid or expired", content = @Content)
    })
    @PostMapping("/verify-code")
    public ResponseEntity<Void> verifyCode(@Valid @RequestBody VerifyCodeRequest request) {
        registrationService.verifyCode(request);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Resend one-time code",
            description = "Generates and sends a new one-time code (valid 5 minutes) to the already verified contact channel. "
                    + "The session must be in CONTACT_VERIFIED status."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "New code sent", content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "410", description = "Session invalid or expired", content = @Content),
            @ApiResponse(responseCode = "429", description = "Less than 60 seconds since the last code, or too many codes", content = @Content)
    })
    @PostMapping("/resend-code")
    public ResponseEntity<Void> resendCode(@Valid @RequestBody ResendCodeRequest request) {
        registrationService.resendCode(request);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Complete registration",
            description = "Creates the user account (role CUSTOMER) for a session in CODE_VERIFIED status, "
                    + "links it to the existing customer, and closes the registration session. "
                    + "The submitted email must match the customer's email on file and must not already be used by another user."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "User account created",
                    content = @Content(schema = @Schema(implementation = RegisterResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request body, or email mismatched", content = @Content),
            @ApiResponse(responseCode = "409", description = "Email already exists, or the customer has no email", content = @Content),
            @ApiResponse(responseCode = "410", description = "Session invalid or expired", content = @Content)
    })
    @PostMapping("/complete")
    public ResponseEntity<RegisterResponse> complete(@Valid @RequestBody CompleteRegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrationService.completeRegistration(request));
    }
}