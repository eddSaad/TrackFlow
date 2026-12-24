package com.TrackFlow.identity.controllers;

import com.TrackFlow.identity.dtos.entities.CustomerDTO;
import com.TrackFlow.identity.dtos.request.CustomerSearchRequest;
import com.TrackFlow.identity.dtos.response.CustomerResponse;
import com.TrackFlow.identity.dtos.response.CustomerSearchResponse;
import com.TrackFlow.identity.services.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/api/customer")
@RequiredArgsConstructor
@Tag(name = "Customer", description = "customer retrieve or creation by Agent")
public class CustomerController {

    private final CustomerService customerService;

    @Operation(
            summary = "Search a customer by ID",
            description = "Looks up a customer by ID type and ID number. "
                    + "It is a POST so that the ID number never appears in a URL."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer found"),
            @ApiResponse(responseCode = "400", description = "Invalid request data", content = @Content),
            @ApiResponse(responseCode = "404", description = "Unknown customer", content = @Content)
    })
    @PostMapping("/search")
    public ResponseEntity<CustomerSearchResponse> search(@Valid @RequestBody CustomerSearchRequest request) {
        return ResponseEntity.ok(customerService.search(request));
    }

    @Operation(
            summary = "Find or Create a customer by an Agent",
            description = """
            Looks up a customer by ID type and ID number.
            If no customer exists, creates one with the provided data.
            If the customer exists, the names must match the saved ones; then the phone, and the email if one is given, are saved.
            """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Existing or newly created customer returned"),
            @ApiResponse(responseCode = "400", description = "Invalid request data", content = @Content),
            @ApiResponse(responseCode = "409", description = "This ID belongs to another name", content = @Content)
    })
    @PostMapping("/find-or-create")
    public ResponseEntity<CustomerResponse> findOrCreateCustomer(@Valid @RequestBody CustomerDTO customerDTO) {
        return ResponseEntity.ok(customerService.findOrCreateCustomer(customerDTO));
    }
}
