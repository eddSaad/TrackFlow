package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.TransportState;
import com.TrackFlow.shipment.entities.enums.TransportType;
import com.TrackFlow.shipment.security.Dispatcher;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/** A round or a trip of a driver. */
@Entity
@Table(uniqueConstraints = {
                @UniqueConstraint(name = "uk_transport_round", columnNames = "round_key"),
                @UniqueConstraint(name = "uk_transport_driver", columnNames = "driver_on_road_id")
        },
        indexes = {
                @Index(name = "ix_transport_start", columnList = "start_city_code, departure"),
                @Index(name = "ix_transport_destination", columnList = "destination_city_code, departure")
        })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Transport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TransportType type;

    @Column(nullable = false, length = 10)
    private String startCityCode;

    /** Only for a TRIP. */
    @Column(length = 10)
    private String destinationCityCode;

    /** Day and time of a ROUND, in the time zone of the deliveries. */
    private LocalDateTime scheduledAt;

    /** City, day and time of a ROUND: the database refuses a second one. */
    @Column(length = 40)
    private String roundKey;

    @Column(nullable = false)
    private UUID driverId;

    @Column(nullable = false, length = 201)
    private String driverName;

    /** The driver until he is back: the database refuses a second transport on the road. */
    private UUID driverOnRoadId;

    @Column(nullable = false)
    private Instant departure;

    /** Null while the transport is on the road. */
    private Instant returnedAt;

    @Column(nullable = false)
    private UUID createdById;

    public static Transport round(Dispatcher dispatcher, Driver driver, LocalDateTime scheduledAt, Instant now) {
        Transport round = new Transport(TransportType.ROUND, dispatcher, driver, now);
        round.scheduledAt = scheduledAt;
        round.roundKey = dispatcher.cityCode() + " " + scheduledAt;
        return round;
    }

    public static Transport trip(Dispatcher dispatcher, Driver driver, String destinationCityCode, Instant now) {
        Transport trip = new Transport(TransportType.TRIP, dispatcher, driver, now);
        trip.destinationCityCode = destinationCityCode;
        return trip;
    }

    private Transport(TransportType type, Dispatcher dispatcher, Driver driver, Instant now) {
        this.type = type;
        startCityCode = dispatcher.cityCode();
        createdById = dispatcher.id();
        driverId = driver.id();
        driverName = driver.name();
        driverOnRoadId = driver.id();
        departure = now;
    }

    public boolean isOnRoad() {
        return returnedAt == null;
    }

    public TransportState state() {
        return isOnRoad() ? TransportState.ON_ROAD : TransportState.BACK;
    }

    /** The city of the warehouse where the parcels are unloaded at the end. */
    public String arrivalCityCode() {
        return type == TransportType.TRIP ? destinationCityCode : startCityCode;
    }

    /** Has no effect when the transport is already back. */
    public void comeBack(Instant now) {
        if (isOnRoad()) {
            returnedAt = now;
            driverOnRoadId = null;
        }
    }
}
