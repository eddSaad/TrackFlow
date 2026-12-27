package com.TrackFlow.shipment.repositories;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.ShipmentStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface ShipmentStatusHistoryRepository extends JpaRepository<ShipmentStatusHistory, UUID> {

    @Query("""
            SELECT h.shipment.trackingNumber AS trackingNumber, MAX(h.change.changedAt) AS changedAt
            FROM ShipmentStatusHistory h
            WHERE h.shipment IN :shipments
            GROUP BY h.shipment.trackingNumber""")
    List<LastChange> findLastChanges(Collection<Shipment> shipments);

    interface LastChange {

        String getTrackingNumber();

        Instant getChangedAt();
    }
}
