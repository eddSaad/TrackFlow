package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.AgencySnapshot;
import com.TrackFlow.shipment.entities.CashAmount;
import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Price;
import com.TrackFlow.shipment.entities.Recipient;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.AgentAction;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;
import com.TrackFlow.shipment.security.Agent;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AgentShipmentResponse(
        String trackingNumber,
        ShipmentStatus status,
        UUID customerId,
        String senderName,
        String senderPhone,
        Recipient recipient,
        AgencySnapshot origin,
        AgencySnapshot destination,
        DeliveryMode deliveryMode,
        String streetAddress,
        boolean addressToCorrect,
        boolean goesToAgency,
        BigDecimal weightKg,
        int distanceKm,
        Price price,
        LocalDate expectedDeliveryDate,
        LocalDate lastDayToCollect,
        Instant givenBackAt,
        Instant createdAt,
        Instant updatedAt,
        List<AgentAction> allowedActions,
        BigDecimal cancelRefund,
        CashAmount settlement,
        List<DeliveryTryResponse> tries
) {

    /** The allowed actions and the cancel refund depend on the agent who reads the shipment, and on the moment. */
    public static AgentShipmentResponse from(Shipment shipment, List<DeliveryTry> tries, Agent agent,
                                             LocalDate today, BigDecimal warehouseCancelFee) {
        return new AgentShipmentResponse(
                shipment.getTrackingNumber(),
                shipment.getStatus(),
                shipment.getCustomerId(),
                shipment.getSenderName(),
                shipment.getSenderPhone(),
                shipment.getRecipient(),
                shipment.getOrigin(),
                shipment.getDestination(),
                shipment.getDeliveryMode(),
                shipment.getStreetAddress(),
                shipment.isAddressToCorrect(),
                shipment.isGoesToAgency(),
                shipment.getWeightKg(),
                shipment.getDistanceKm(),
                shipment.getPrice(),
                shipment.getExpectedDeliveryDate(),
                shipment.getLastDayToCollect(),
                shipment.getGivenBack() == null ? null : shipment.getGivenBack().at(),
                shipment.getCreatedAt(),
                shipment.getUpdatedAt(),
                shipment.allowedActions(agent, today),
                shipment.cancelRefund(agent, warehouseCancelFee).orElse(null),
                shipment.settlement().orElse(null),
                tries.stream().map(DeliveryTryResponse::from).toList()
        );
    }
}
