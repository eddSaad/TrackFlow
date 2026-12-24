package com.TrackFlow.identity.dtos.response;

import com.TrackFlow.identity.entities.Customer;

import java.util.UUID;

public record CustomerResponse(
        UUID customerId,
        String firstName,
        String lastName,
        String phone
) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
                customer.getId(), customer.getFirstName(), customer.getLastName(), customer.getPhone());
    }
}
