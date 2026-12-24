package com.TrackFlow.shipment.repositories;

import com.TrackFlow.shipment.entities.RecipientCall;
import com.TrackFlow.shipment.entities.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface RecipientCallRepository extends JpaRepository<RecipientCall, UUID> {

    List<RecipientCall> findByShipmentTrackingNumberOrderByCalledAt(String trackingNumber);

    @Query("""
            SELECT c.shipment.trackingNumber AS trackingNumber, COUNT(c) AS total FROM RecipientCall c
            WHERE c.shipment IN :shipments
            GROUP BY c.shipment.trackingNumber""")
    List<CallCount> countByShipments(Collection<Shipment> shipments);

    interface CallCount {

        String getTrackingNumber();

        int getTotal();
    }
}
