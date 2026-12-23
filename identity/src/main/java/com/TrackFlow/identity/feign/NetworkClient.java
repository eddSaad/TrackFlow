package com.TrackFlow.identity.feign;

import com.TrackFlow.identity.configuration.ServiceTokenFeignConfig;
import com.TrackFlow.identity.dtos.clients.network.AgencyResponse;
import com.TrackFlow.identity.dtos.clients.network.CityResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "network", configuration = ServiceTokenFeignConfig.class)
public interface NetworkClient {

    @GetMapping("/v1/api/network/agencies/{id}")
    AgencyResponse getAgency(@PathVariable("id") UUID id);

    @GetMapping("/v1/api/network/cities/{code}")
    CityResponse getCity(@PathVariable("code") String code);
}
