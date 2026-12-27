package com.TrackFlow.shipment.customers;

import com.TrackFlow.shipment.dtos.response.CustomerShipmentsResponse;
import com.TrackFlow.shipment.dtos.response.CustomerShipmentsResponse.Counts;
import com.TrackFlow.shipment.dtos.response.CustomerShipmentsResponse.Item;
import com.TrackFlow.shipment.dtos.response.CustomerShipmentsResponse.ToTakeBack;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.ShipmentGroup;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository.StatusCount;
import com.TrackFlow.shipment.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The shipments of the logged-in customer. */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerShipmentsService {

    private final CurrentUser currentUser;
    private final ShipmentRepository shipmentRepository;
    private final StatusDates statusDates;

    @Transactional(readOnly = true)
    public CustomerShipmentsResponse find(ShipmentGroup group, int page, int size) {
        UUID customerId = currentUser.customerId();
        List<StatusCount> counts = shipmentRepository.countByStatus(customerId);
        long total = count(counts, group);
        return new CustomerShipmentsResponse(
                findPage(customerId, group, page, size),
                page, size, total, Math.toIntExact(Math.ceilDiv(total, size)),
                new Counts(
                        count(counts, ShipmentGroup.ALL),
                        count(counts, ShipmentGroup.ON_THE_WAY),
                        count(counts, ShipmentGroup.DELIVERED),
                        count(counts, ShipmentGroup.RETURNED_OR_CANCELED)),
                shipmentRepository.findToTakeBack(customerId).stream().map(ToTakeBack::from).toList());
    }

    private List<Item> findPage(UUID customerId, ShipmentGroup group, int page, int size) {
        List<Shipment> shipments = shipmentRepository.findByCustomerIdAndStatusInOrderByCreatedAtDescTrackingNumberDesc(
                customerId, group.getStatuses(), PageRequest.of(page, size));
        Map<String, Instant> dates = statusDates.of(shipments);
        return shipments.stream()
                .map(shipment -> Item.from(shipment, dates.get(shipment.getTrackingNumber())))
                .toList();
    }

    private static long count(List<StatusCount> counts, ShipmentGroup group) {
        return counts.stream()
                .filter(count -> group.getStatuses().contains(count.getStatus()))
                .mapToLong(StatusCount::getTotal)
                .sum();
    }
}
