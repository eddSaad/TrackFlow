package com.TrackFlow.shipment.repositories;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.LocationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ShipmentRepository extends JpaRepository<Shipment, String> {
    Optional<Shipment> findByTrackingNumber(String trackingNumber);
    Optional<Shipment> findByRequestId(UUID requestId);
    Optional<Shipment> findByTrackingNumberAndCustomerId(String trackingNumber, UUID customerId);

    // Always in the same order, so that two simultaneous requests cannot block each other

    List<Shipment> findByTrackingNumberInOrderByTrackingNumber(Collection<String> trackingNumbers);

    List<Shipment> findByLocationTypeAndLocationCityCodeOrderByTrackingNumber(LocationType type, String cityCode);

    /** The parcels that the agencies of this city could give to a round. */
    @Query("""
            SELECT s FROM Shipment s
            WHERE s.location.type = AGENCY AND s.location.cityCode = :cityCode
              AND s.status IN (RECEIVED_AT_AGENCY, RETURNING)
            ORDER BY s.trackingNumber""")
    List<Shipment> findGivableInCity(String cityCode);

    /** The parcels in this agency, without those that a customer took. */
    @Query("""
            SELECT s FROM Shipment s
            WHERE s.location.type = AGENCY AND s.location.agencyId = :agencyId
              AND s.status <> DELIVERED AND s.givenBack.at IS NULL
            ORDER BY s.trackingNumber""")
    List<Shipment> findStoredInAgency(UUID agencyId);
}
