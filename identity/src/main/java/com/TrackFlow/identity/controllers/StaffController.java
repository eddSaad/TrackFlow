package com.TrackFlow.identity.controllers;

import com.TrackFlow.identity.dtos.request.CreateStaffRequest;
import com.TrackFlow.identity.dtos.request.StaffFilter;
import com.TrackFlow.identity.dtos.request.UpdateStaffActiveRequest;
import com.TrackFlow.identity.dtos.request.UpdateStaffRequest;
import com.TrackFlow.identity.dtos.response.PageResponse;
import com.TrackFlow.identity.dtos.response.StaffResponse;
import com.TrackFlow.identity.entities.CustomUserDetails;
import com.TrackFlow.identity.entities.enums.Role;
import com.TrackFlow.identity.services.StaffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Staff", description = "Staff accounts, reserved for admins")
@RestController
@RequestMapping("/v1/api/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffService staffService;

    @Operation(summary = "List the staff, with optional filters")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "One page of staff members"),
            @ApiResponse(responseCode = "400", description = "Invalid parameter", content = @Content),
            @ApiResponse(responseCode = "403", description = "Caller is not an admin", content = @Content)
    })
    @GetMapping
    public PageResponse<StaffResponse> search(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) UUID agencyId,
            @RequestParam(required = false) String cityCode,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return staffService.search(new StaffFilter(role, agencyId, cityCode, active), page, size);
    }

    @Operation(summary = "Get a staff member")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Staff member found"),
            @ApiResponse(responseCode = "403", description = "Caller is not an admin", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown staff member", content = @Content)
    })
    @GetMapping("/{id}")
    public StaffResponse get(@PathVariable UUID id) {
        return staffService.get(id);
    }

    @Operation(
            summary = "Create an agent, a dispatcher or a driver",
            description = "The account is not activated: the employee receives an invitation to choose a password."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Account created"),
            @ApiResponse(responseCode = "400", description = "Invalid data, unknown or inactive agency, unknown city", content = @Content),
            @ApiResponse(responseCode = "403", description = "Caller is not an admin", content = @Content),
            @ApiResponse(responseCode = "409", description = "Email or ID number already used", content = @Content),
            @ApiResponse(responseCode = "503", description = "Network service unavailable, nothing is saved", content = @Content)
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse create(@Valid @RequestBody CreateStaffRequest request) {
        return staffService.create(request);
    }

    @Operation(summary = "Change the names, phone, agency or city, and driver type")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Staff member updated"),
            @ApiResponse(responseCode = "400", description = "Invalid data, unknown or inactive agency, unknown city", content = @Content),
            @ApiResponse(responseCode = "403", description = "Caller is not an admin", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown staff member", content = @Content),
            @ApiResponse(responseCode = "503", description = "Network service unavailable, nothing is saved", content = @Content)
    })
    @PutMapping("/{id}")
    public StaffResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateStaffRequest request) {
        return staffService.update(id, request);
    }

    @Operation(summary = "Activate or deactivate a staff member")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Staff member updated"),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content),
            @ApiResponse(responseCode = "403", description = "Caller is not an admin", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown staff member", content = @Content),
            @ApiResponse(responseCode = "409", description = "An admin cannot deactivate himself", content = @Content)
    })
    @PatchMapping("/{id}/active")
    public StaffResponse setActive(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStaffActiveRequest request,
            @Parameter(hidden = true) @AuthenticationPrincipal CustomUserDetails admin) {
        return staffService.setActive(id, request.active(), admin.getUser().getId());
    }

    @Operation(summary = "Send the invitation again")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Invitation sent"),
            @ApiResponse(responseCode = "403", description = "Caller is not an admin", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown staff member", content = @Content),
            @ApiResponse(responseCode = "409", description = "Account already activated, or disabled", content = @Content),
            @ApiResponse(responseCode = "503", description = "Notification service unavailable", content = @Content)
    })
    @PostMapping("/{id}/invitation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendInvitation(@PathVariable UUID id) {
        staffService.sendInvitation(id);
    }
}
