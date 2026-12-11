package com.TrackFlow.shipment.clients;

import com.TrackFlow.shipment.dtos.entitiesDTO.CustomerDTO;
import com.TrackFlow.shipment.dtos.response.CustomerResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
        name = "identity-service"
)
public interface IdentityClient {

    @PostMapping("/v1/api/customer/find-or-create")
    CustomerResponse getCustomerIdByIdNumber(
            @RequestBody CustomerDTO customerDTO
    );
}