package com.TrackFlow.shipment.repositories;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.ShipmentStatusHistory;
import jakarta.persistence.QueryHint;
import org.hibernate.jpa.HibernateHints;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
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

    @Query("""
            SELECT s.destination.cityCode AS cityCode, s.createdAt AS createdAt, h.change.changedAt AS deliveredAt
            FROM ShipmentStatusHistory h JOIN h.shipment s
            WHERE h.toStatus = DELIVERED AND h.change.changedAt >= :start AND h.change.changedAt < :end""")
    @QueryHints(@QueryHint(name = HibernateHints.HINT_FETCH_SIZE, value = "1000"))
    List<Delivery> findDeliveries(Instant start, Instant end);

    interface Delivery {

        String getCityCode();

        Instant getCreatedAt();

        Instant getDeliveredAt();
    }

    interface LastChange {

        String getTrackingNumber();

        Instant getChangedAt();
    }
}
