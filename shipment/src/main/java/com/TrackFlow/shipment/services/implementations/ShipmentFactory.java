package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import com.TrackFlow.shipment.dtos.requests.CreateShipmentRequest;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.security.Agent;
import com.TrackFlow.shipment.services.implementations.ShipmentQuoter.Quote;
import com.TrackFlow.shipment.services.interfaces.TrackingNumberGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ShipmentFactory {

    private final TrackingNumberGenerator trackingNumberGenerator;

    /** The shipment has no status yet. */
    public Shipment build(CreateShipmentRequest request, Quote quote, CustomerResponse sender, Agent agent) {
        return Shipment.builder()
                .trackingNumber(trackingNumberGenerator.generate())
                .requestId(request.requestId())
                .customerId(sender.customerId())
                .senderName(sender.firstName() + " " + sender.lastName())
                .senderPhone(sender.phone())
                .senderEmail(sender.email())
                .recipient(request.recipient().toRecipient())
                .origin(quote.route().origin())
                .destination(quote.route().destination())
                .deliveryMode(request.deliveryMode())
                .streetAddress(request.streetAddress())
                .weightKg(request.weightKg())
                .distanceKm(quote.route().distanceKm())
                .expectedDeliveryDate(quote.expectedDeliveryDate())
                .price(quote.price())
                .createdById(agent.id())
                .build();
    }
}
