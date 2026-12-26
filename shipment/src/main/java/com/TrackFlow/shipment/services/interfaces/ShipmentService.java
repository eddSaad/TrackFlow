package com.TrackFlow.shipment.services.interfaces;

import com.TrackFlow.shipment.dtos.requests.CreateShipmentRequest;
import com.TrackFlow.shipment.dtos.requests.QuoteRequest;
import com.TrackFlow.shipment.dtos.response.AgentShipmentResponse;
import com.TrackFlow.shipment.dtos.response.CustomerShipmentResponse;
import com.TrackFlow.shipment.dtos.response.QuoteResponse;

import java.math.BigDecimal;

public interface ShipmentService {

    QuoteResponse quote(QuoteRequest request);

    CreationResult create(CreateShipmentRequest request);

    AgentShipmentResponse getForAgent(String trackingNumber);

    AgentShipmentResponse cancel(String trackingNumber, BigDecimal refund);

    /** The recipient collects the parcel. */
    AgentShipmentResponse handOver(String trackingNumber);

    /** The recipient did not come: the parcel returns to its origin agency. */
    AgentShipmentResponse sendBack(String trackingNumber);

    /** The sender takes back a returned or canceled parcel, and gets his refund or pays the return fee. */
    AgentShipmentResponse giveBack(String trackingNumber, BigDecimal amount);

    CustomerShipmentResponse getForCustomer(String trackingNumber);

    /** isNew is false when the same request was already received. */
    record CreationResult(AgentShipmentResponse shipment, boolean isNew) {
    }
}
