package com.TrackFlow.shipment.repositories;

import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.enums.CollectionState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollectionRequestRepository extends JpaRepository<CollectionRequest, UUID> {

    Optional<CollectionRequest> findByRequestId(UUID requestId);

    Optional<CollectionRequest> findByIdAndOriginAgencyId(UUID id, UUID agencyId);

    // Always in the same order, so that two simultaneous requests cannot block each other
    List<CollectionRequest> findByIdInOrderById(Collection<UUID> ids);

    List<CollectionRequest> findByOriginCityCodeAndState(String cityCode, CollectionState state);

    /** The requests that are not finished, and those finished since this moment. */
    @Query("""
            SELECT r FROM CollectionRequest r
            WHERE r.origin.agencyId = :agencyId
              AND (r.state IN (PLANNED, TO_CALL_AGAIN) OR r.finishedAt >= :finishedSince)""")
    List<CollectionRequest> findOfAgency(UUID agencyId, Instant finishedSince);

    /** The parcels that the drivers of this city have not brought to the warehouse. */
    @Query("""
            SELECT r FROM CollectionRequest r JOIN FETCH r.shipment
            WHERE r.origin.cityCode = :cityCode AND r.state = COLLECTED AND r.receipt.at IS NULL
            ORDER BY r.shipment.trackingNumber""")
    List<CollectionRequest> findToReceiveInCity(String cityCode);

    /** The planned visits of a driver, and the parcels that he must bring to the warehouse. */
    @Query("""
            SELECT r FROM CollectionRequest r LEFT JOIN FETCH r.shipment
            WHERE r.driver.id = :driverId
              AND (r.state = PLANNED OR r.state = COLLECTED AND r.receipt.at IS NULL)""")
    List<CollectionRequest> findOpenOfDriver(UUID driverId);

    @Query("""
            SELECT r FROM CollectionRequest r LEFT JOIN FETCH r.shipment
            WHERE r.id = :id AND r.driver.id = :driverId""")
    Optional<CollectionRequest> findOfDriver(UUID id, UUID driverId);
}
