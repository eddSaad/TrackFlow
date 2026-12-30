package com.TrackFlow.shipment.repositories;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.LocationType;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.hibernate.jpa.HibernateHints;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.stereotype.Repository;

import java.time.Instant;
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

    /**
     * For a change around a parcel that does not change the parcel itself: its new version makes
     * a simultaneous change of the parcel fail.
     */
    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    List<Shipment> findWithNewVersionByTrackingNumberInOrderByTrackingNumber(Collection<String> trackingNumbers);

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

    /** A list and not a page, because the counts already give the total. */
    List<Shipment> findByCustomerIdAndStatusInOrderByCreatedAtDescTrackingNumberDesc(
            UUID customerId, Collection<ShipmentStatus> statuses, Pageable page);

    @Query("SELECT s.status AS status, COUNT(s) AS total FROM Shipment s WHERE s.customerId = :customerId GROUP BY s.status")
    List<StatusCount> countByStatus(UUID customerId);

    /** The parcels of this customer that wait for him at their origin agency. */
    @Query("""
            SELECT s FROM Shipment s
            WHERE s.customerId = :customerId AND s.status IN (RETURNED, CANCELED)
              AND s.location.type = AGENCY AND s.location.agencyId = s.origin.agencyId
              AND s.givenBack.at IS NULL
            ORDER BY s.createdAt DESC, s.trackingNumber DESC""")
    List<Shipment> findToTakeBack(UUID customerId);

    @Query("""
            SELECT s.origin.cityCode AS cityCode, s.createdAt AS createdAt FROM Shipment s
            WHERE s.createdAt >= :start AND s.createdAt < :end""")
    @QueryHints(@QueryHint(name = HibernateHints.HINT_FETCH_SIZE, value = "1000"))
    List<NewParcel> findNewParcels(Instant start, Instant end);

    interface NewParcel {

        String getCityCode();

        Instant getCreatedAt();
    }

    interface StatusCount {

        ShipmentStatus getStatus();

        long getTotal();
    }
}
