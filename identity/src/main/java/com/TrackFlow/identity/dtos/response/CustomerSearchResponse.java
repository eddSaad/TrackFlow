package com.TrackFlow.identity.dtos.response;

import com.TrackFlow.identity.entities.Customer;

import java.util.UUID;

public record CustomerSearchResponse(
        UUID id,
        String firstName,
        String lastName,
        String phone,
        String email
) {

    public static CustomerSearchResponse from(Customer customer) {
        return new CustomerSearchResponse(customer.getId(), customer.getFirstName(), customer.getLastName(),
                customer.getPhone(), customer.getEmail());
    }
}
