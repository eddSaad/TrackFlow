package com.TrackFlow.shipment.homes;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Driver;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.NextStepType;
import com.TrackFlow.shipment.repositories.DeliveryTryRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.security.Dispatcher;
import com.TrackFlow.shipment.transport.ParcelCheck;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Gives parcels to a driver in one short transaction. The driver is checked in identity before. */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeliveryTryStarter {

    private final ShipmentRepository shipmentRepository;
    private final DeliveryTryRepository deliveryTryRepository;
    private final HomeDeliveryProperties properties;
    private final DeliveryClock clock;

    @Transactional
    public void give(Set<String> trackingNumbers, Driver driver, Dispatcher dispatcher) {
        List<Shipment> parcels =
                shipmentRepository.findWithNewVersionByTrackingNumberInOrderByTrackingNumber(trackingNumbers);
        check(parcels, trackingNumbers, driver, dispatcher);
        Map<String, DeliveryTry> openTries = deliveryTryRepository.findByOpenTrackingNumberIn(trackingNumbers).stream()
                .collect(Collectors.toMap(DeliveryTry::getOpenTrackingNumber, Function.identity()));
        Instant now = clock.instant();
        openTries.values().forEach(open -> open.giveTo(driver, dispatcher, now));
        deliveryTryRepository.saveAll(parcels.stream()
                .filter(parcel -> !openTries.containsKey(parcel.getTrackingNumber()))
                .map(parcel -> new DeliveryTry(parcel, driver, dispatcher, now))
                .toList());
        log.info("{} home deliveries given to the driver {}", parcels.size(), driver.id());
    }

    private void check(List<Shipment> parcels, Set<String> requested, Driver driver, Dispatcher dispatcher) {
        ParcelCheck.allFound(requested, parcels.stream()
                .filter(parcel -> parcel.getLocation().isWarehouseOf(dispatcher.cityCode()))
                .filter(parcel -> parcel.nextStep().type() == NextStepType.HOME_DELIVERY));
        ParcelCheck.noneMatch(parcels, Shipment::isAddressToCorrect, "The address of these parcels must be corrected");
        BigDecimal maxWeight = properties.maxWeightKg().get(driver.type());
        ParcelCheck.noneMatch(parcels, parcel -> parcel.getWeightKg().compareTo(maxWeight) > 0,
                "These parcels are too heavy for this driver");
    }
}
