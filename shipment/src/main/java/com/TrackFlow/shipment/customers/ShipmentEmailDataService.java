package com.TrackFlow.shipment.customers;

import com.TrackFlow.shipment.clients.NetworkClient;
import com.TrackFlow.shipment.dtos.response.ShipmentEmailResponse;
import com.TrackFlow.shipment.dtos.response.ShipmentEmailResponse.Agency;
import com.TrackFlow.shipment.entities.AgencySnapshot;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/** Gives the data of an email. No transaction, because the network service is called here. */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('SERVICE')")
public class ShipmentEmailDataService {

    private final ShipmentRepository shipmentRepository;
    private final StatusDates statusDates;
    private final NetworkClient networkClient;

    public ShipmentEmailResponse find(String trackingNumber) {
        Shipment shipment = shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ShipmentNotFoundException(trackingNumber));
        Instant statusChangedAt = statusDates.of(List.of(shipment)).get(trackingNumber);
        return ShipmentEmailResponse.from(shipment, statusChangedAt,
                toAgency(shipment.getOrigin()), toAgency(shipment.getDestination()));
    }

    private Agency toAgency(AgencySnapshot agency) {
        return Agency.from(agency.agencyName(),
                networkClient.getCity(agency.cityCode()), networkClient.getAgency(agency.agencyId()));
    }
}
