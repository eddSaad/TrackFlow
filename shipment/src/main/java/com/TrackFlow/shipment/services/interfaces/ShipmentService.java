package com.TrackFlow.shipment.services.interfaces;

import com.TrackFlow.shipment.dtos.requests.CreateShipmentRequest;
import com.TrackFlow.shipment.dtos.requests.QuoteRequest;
import com.TrackFlow.shipment.dtos.response.AgentShipmentResponse;
import com.TrackFlow.shipment.dtos.response.CustomerShipmentResponse;
import com.TrackFlow.shipment.dtos.response.QuoteResponse;

public interface ShipmentService {

    QuoteResponse quote(QuoteRequest request);

    CreationResult create(CreateShipmentRequest request);

    AgentShipmentResponse getForAgent(String trackingNumber);

    AgentShipmentResponse cancel(String trackingNumber);

    CustomerShipmentResponse getForCustomer(String trackingNumber);

    /** isNew is false when the same request was already received. */
    record CreationResult(AgentShipmentResponse shipment, boolean isNew) {
    }
}
