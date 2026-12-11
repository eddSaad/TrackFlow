package com.TrackFlow.identity.controllers;

import com.TrackFlow.identity.dtos.entities.CustomerDTO;
import com.TrackFlow.identity.dtos.response.CustomerResponse;
import com.TrackFlow.identity.entities.Customer;
import com.TrackFlow.identity.services.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/api/customer")
@Tag(name = "Customer", description = "customer retrieve or creation by Agent")
public class CustomerController {

    private final CustomerService customerServiceImpl;

    public CustomerController(CustomerService customerServiceImpl){
        this.customerServiceImpl = customerServiceImpl;
    }
    @Operation(
            summary = "Find or Create a customer by an Agent",
            description = """
            Looks up a customer by ID type and ID number.
            If no customer exists, creates one with the provided data.
            Returns the existing or newly created customer.
            """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Existing customer returned"),
            @ApiResponse(responseCode = "201", description = "Customer created"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    @PostMapping("/find-or-create")
    public ResponseEntity<CustomerResponse> findOrCreateCustomer(
            @Valid @RequestBody CustomerDTO customerDTO) {

        Customer customer = customerServiceImpl.findOrCreateCustomer(customerDTO);

        CustomerResponse response = new CustomerResponse(customer.getId());

        return ResponseEntity.ok(response);
    }
}
