package com.TrackFlow.identity.services;

import com.TrackFlow.identity.dtos.entities.CustomerDTO;
import com.TrackFlow.identity.dtos.request.CustomerSearchRequest;
import com.TrackFlow.identity.dtos.response.CustomerResponse;
import com.TrackFlow.identity.dtos.response.CustomerSearchResponse;

public interface CustomerService {
    CustomerSearchResponse search(CustomerSearchRequest request);

    CustomerResponse findOrCreateCustomer(CustomerDTO customerDTO);
}
