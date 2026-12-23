package com.TrackFlow.identity.controllers;

import com.TrackFlow.identity.dtos.request.PasswordCodeRequest;
import com.TrackFlow.identity.dtos.request.ResetPasswordRequest;
import com.TrackFlow.identity.services.PasswordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/api/auth/password")
@RequiredArgsConstructor
@Tag(name = "Password", description = "Choose a password with a code sent by email: staff activation and forgotten passwords")
public class PasswordController {

    private final PasswordService passwordService;

    @Operation(
            summary = "Ask for a password code",
            description = "Public endpoint. Always answers 204, so that it does not reveal which accounts exist."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Request received"),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content)
    })
    @PostMapping("/code")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void requestCode(@Valid @RequestBody PasswordCodeRequest request) {
        passwordService.requestCode(request.email());
    }

    @Operation(
            summary = "Set a password with a code",
            description = "Public endpoint. Sets the password and activates the account."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Password set"),
            @ApiResponse(responseCode = "400", description = "Invalid request body, or wrong, expired or used code", content = @Content)
    })
    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordService.resetPassword(request);
    }
}
