package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import com.TrackFlow.shipment.dtos.requests.CreateShipmentRequest;
import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.Sender;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.Shipment.ShipmentBuilder;
import com.TrackFlow.shipment.security.Agent;
import com.TrackFlow.shipment.security.DeliveryPerson;
import com.TrackFlow.shipment.security.Employee;
import com.TrackFlow.shipment.services.implementations.ShipmentQuoter.Quote;
import com.TrackFlow.shipment.services.interfaces.TrackingNumberGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class ShipmentFactory {

    private final TrackingNumberGenerator trackingNumberGenerator;

    /** The shipment has no status yet. */
    public Shipment build(CreateShipmentRequest request, Quote quote, CustomerResponse sender, Agent agent) {
        return builder(quote, request.weightKg(), agent)
                .requestId(request.requestId())
                .customerId(sender.customerId())
                .senderName(sender.firstName() + " " + sender.lastName())
                .senderPhone(sender.phone())
                .senderEmail(sender.email())
                .recipient(request.recipient().toRecipient())
                .deliveryMode(request.deliveryMode())
                .streetAddress(request.streetAddress())
                .build();
    }

    /** The parcel of a home collection: its id is the requestId, so that it gives one shipment. */
    public Shipment build(CollectionRequest collection, BigDecimal weightKg, Quote quote, DeliveryPerson driver) {
        Sender sender = collection.getSender();
        return builder(quote, weightKg, driver)
                .requestId(collection.getId())
                .customerId(sender.customerId())
                .senderName(sender.name())
                .senderPhone(sender.phone())
                .senderEmail(sender.email())
                .recipient(collection.getRecipient())
                .deliveryMode(collection.getDeliveryMode())
                .streetAddress(collection.getStreetAddress())
                .build();
    }

    private ShipmentBuilder builder(Quote quote, BigDecimal weightKg, Employee employee) {
        return Shipment.builder()
                .trackingNumber(trackingNumberGenerator.generate())
                .origin(quote.route().origin())
                .destination(quote.route().destination())
                .distanceKm(quote.route().distanceKm())
                .expectedDeliveryDate(quote.expectedDeliveryDate())
                .price(quote.price())
                .weightKg(weightKg)
                .createdById(employee.id());
    }
}
