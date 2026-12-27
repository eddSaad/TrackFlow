package com.TrackFlow.shipment.clients;

import com.TrackFlow.shipment.dtos.clients.AgencyResponse;
import com.TrackFlow.shipment.dtos.clients.CityResponse;
import com.TrackFlow.shipment.dtos.clients.DistanceResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@FeignClient(name = "network")
public interface NetworkClient {

    @GetMapping("/v1/api/network/agencies/{id}")
    AgencyResponse getAgency(@PathVariable("id") UUID id);

    @GetMapping("/v1/api/network/cities/{code}")
    CityResponse getCity(@PathVariable("code") String code);

    @GetMapping("/v1/api/network/distance")
    DistanceResponse getDistance(@RequestParam("from") String fromCityCode, @RequestParam("to") String toCityCode);
}
