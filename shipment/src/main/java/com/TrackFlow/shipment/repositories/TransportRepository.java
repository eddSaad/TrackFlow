package com.TrackFlow.shipment.repositories;

import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.enums.TransportType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransportRepository extends JpaRepository<Transport, UUID> {

    /** Locked, so that no parcel is given to a round that comes back at the same moment. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Transport> findWithLockById(UUID id);

    boolean existsByRoundKey(String roundKey);

    boolean existsByDriverOnRoadId(UUID driverId);

    Optional<Transport> findByDriverOnRoadId(UUID driverId);

    List<Transport> findByTypeAndStartCityCodeAndDepartureGreaterThanEqualOrderByDeparture(
            TransportType type, String startCityCode, Instant since);

    List<Transport> findByTypeAndStartCityCodeAndReturnedAtIsNullOrderByDeparture(
            TransportType type, String startCityCode);

    /** The rounds and trips that end in this city, and are on the road or have parcels to confirm. */
    @Query("""
            SELECT t FROM Transport t
            WHERE (t.type = ROUND AND t.startCityCode = :cityCode OR t.type = TRIP AND t.destinationCityCode = :cityCode)
              AND (t.returnedAt IS NULL
                   OR EXISTS (SELECT 1 FROM TransportLine l WHERE l.transport = t AND l.confirmedAt IS NULL))
            ORDER BY t.departure""")
    List<Transport> findArrivals(String cityCode);
}
