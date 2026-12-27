package com.TrackFlow.identity.dtos.response;

import com.TrackFlow.identity.entities.Customer;

import java.util.UUID;

/** The email is null when the customer has none. */
public record CustomerResponse(
        UUID customerId,
        String firstName,
        String lastName,
        String phone,
        String email
) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getFirstName(), customer.getLastName(),
                customer.getPhone(), customer.getEmail());
    }
}
