package com.TrackFlow.notification.clients;

import com.TrackFlow.notification.configuration.ServiceTokenFeignConfig;
import com.TrackFlow.notification.dtos.clients.ShipmentEmailData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "shipment", configuration = ServiceTokenFeignConfig.class)
public interface ShipmentClient {

    @GetMapping("/v1/api/shipment/internal/{trackingNumber}/email")
    ShipmentEmailData getEmailData(@PathVariable("trackingNumber") String trackingNumber);
}
