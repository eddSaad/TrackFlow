package com.TrackFlow.shipment.clients;

import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import com.TrackFlow.shipment.dtos.clients.DriverResponse;
import com.TrackFlow.shipment.dtos.entitiesDTO.CustomerDTO;
import com.TrackFlow.shipment.entities.enums.DriverType;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "identity")
public interface IdentityClient {

    @PostMapping("/v1/api/customer/find-or-create")
    CustomerResponse findOrCreateCustomer(@RequestBody CustomerDTO customerDTO);

    /** The active drivers of the city of the logged-in dispatcher. */
    @GetMapping("/v1/api/staff/drivers")
    List<DriverResponse> getDrivers(@RequestParam("type") DriverType type);
}
