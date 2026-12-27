package com.TrackFlow.shipment.customers;

import com.TrackFlow.shipment.dtos.response.PublicShipmentResponse;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentNotFoundException;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** What everybody can read about a shipment, without login. */
@Service
@RequiredArgsConstructor
public class PublicShipmentService {

    private static final Pattern TRACKING_NUMBER = Pattern.compile("TF-\\d{8}-[0-9A-F]{8}");

    private final ShipmentRepository shipmentRepository;

    public PublicShipmentResponse find(String typedNumber) {
        return Optional.of(typedNumber.strip().toUpperCase(Locale.ROOT))
                .filter(number -> TRACKING_NUMBER.matcher(number).matches())
                .flatMap(shipmentRepository::findByTrackingNumber)
                .map(PublicShipmentResponse::from)
                .orElseThrow(ShipmentNotFoundException::new);
    }
}
