package com.TrackFlow.shipment.clients;

import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import com.TrackFlow.shipment.dtos.entitiesDTO.CustomerDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "identity")
public interface IdentityClient {

    @PostMapping("/v1/api/customer/find-or-create")
    CustomerResponse findOrCreateCustomer(@RequestBody CustomerDTO customerDTO);
}
