package com.TrackFlow.shipment.repositories;

import com.TrackFlow.shipment.entities.DeliveryTry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The open tries are read with their shipments, always in the same order. */
public interface DeliveryTryRepository extends JpaRepository<DeliveryTry, UUID> {

    @Query("""
            SELECT t FROM DeliveryTry t JOIN FETCH t.shipment
            WHERE t.cityCode = :cityCode AND t.openTrackingNumber IS NOT NULL
            ORDER BY t.openTrackingNumber""")
    List<DeliveryTry> findOpenInCity(String cityCode);

    @Query("""
            SELECT t FROM DeliveryTry t JOIN FETCH t.shipment
            WHERE t.driverId = :driverId AND t.openTrackingNumber IS NOT NULL
            ORDER BY t.openTrackingNumber""")
    List<DeliveryTry> findOpenOfDriver(UUID driverId);

    /** The last try of a parcel, open or not. */
    Optional<DeliveryTry> findFirstByShipmentTrackingNumberOrderByGivenAtDesc(String trackingNumber);

    Optional<DeliveryTry> findByOpenTrackingNumber(String trackingNumber);

    List<DeliveryTry> findByOpenTrackingNumberIn(Collection<String> trackingNumbers);

    /** The tries that a driver really started. */
    List<DeliveryTry> findByShipmentTrackingNumberAndTakenAtIsNotNullOrderByTakenAt(String trackingNumber);

    /** Without the parcels that the driver had no time to deliver: he never went there. */
    @Query("""
            SELECT t.cityCode AS cityCode, COUNT(t) AS tries,
              COUNT(CASE WHEN t.result = DELIVERED THEN 1 END) AS deliveries
            FROM DeliveryTry t
            WHERE t.finishedAt >= :start AND t.finishedAt < :end
              AND (t.failureReason IS NULL OR t.failureReason <> NOT_ATTEMPTED)
            GROUP BY t.cityCode""")
    List<CityTries> countFinishedByCity(Instant start, Instant end);

    interface CityTries {

        String getCityCode();

        long getTries();

        long getDeliveries();
    }
}
