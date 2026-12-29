package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.ClosingReason;
import com.TrackFlow.shipment.entities.enums.CollectionState;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.DriverType;
import com.TrackFlow.shipment.entities.enums.HalfDay;
import com.TrackFlow.shipment.entities.enums.VisitFailure;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidShipmentException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import com.TrackFlow.shipment.security.Dispatcher;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.UUID;

/** A sender asks for a driver to collect a parcel at home. The shipment is created only when the driver has it. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_collection_request_id", columnNames = "request_id"),
        indexes = {
                @Index(name = "ix_collection_agency", columnList = "origin_agency_id, state"),
                @Index(name = "ix_collection_city", columnList = "origin_city_code, state"),
                @Index(name = "ix_collection_driver", columnList = "driver_id, state")
        })
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CollectionRequest {

    public static final Comparator<CollectionRequest> BY_VISIT = Comparator
            .comparing(CollectionRequest::getVisitDay)
            .thenComparing(CollectionRequest::getHalfDay)
            .thenComparing(CollectionRequest::getCreatedAt)
            .thenComparing(CollectionRequest::getId);

    /** Also the requestId of the shipment, so that a request gives one shipment. */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Chosen by the client: the same request sent twice is saved once. */
    @Column(nullable = false, updatable = false)
    private UUID requestId;

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false, updatable = false)
    private UUID recordedById;

    @Column(nullable = false, updatable = false, length = 201)
    private String recordedByName;

    /** The agency that took the call. */
    @Embedded
    @AttributeOverride(name = "agencyId", column = @Column(name = "origin_agency_id", nullable = false))
    @AttributeOverride(name = "agencyName", column = @Column(name = "origin_agency_name", nullable = false, length = 100))
    @AttributeOverride(name = "cityCode", column = @Column(name = "origin_city_code", nullable = false, length = 10))
    private AgencySnapshot origin;

    @Embedded
    private Sender sender;

    /** Where the driver collects the parcel. */
    @Column(nullable = false)
    private String collectionAddress;

    @Embedded
    private Recipient recipient;

    @Embedded
    @AttributeOverride(name = "agencyId", column = @Column(name = "destination_agency_id", nullable = false))
    @AttributeOverride(name = "agencyName", column = @Column(name = "destination_agency_name", nullable = false, length = 100))
    @AttributeOverride(name = "cityCode", column = @Column(name = "destination_city_code", nullable = false, length = 10))
    private AgencySnapshot destination;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private DeliveryMode deliveryMode;

    /** Only for a HOME delivery. */
    private String streetAddress;

    @Column(nullable = false)
    private LocalDate visitDay;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private HalfDay halfDay;

    /** Said by the sender, or seen by a driver on a motorbike. */
    @Column(name = "more_than_20_kg", nullable = false)
    private boolean moreThan20Kg;

    /** Null when no driver has the visit. After a missed visit, its driver stays until a new visit is planned. */
    @Embedded
    private Driver driver;

    @Column(nullable = false)
    private int missedVisits;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private CollectionState state;

    /** Only for CLOSED. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ClosingReason closingReason;

    /** When the request became COLLECTED or CLOSED. */
    private Instant finishedAt;

    /** Only for COLLECTED. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tracking_number")
    private Shipment shipment;

    /** Null until the dispatcher has the parcel and its cash. */
    @Embedded
    private WarehouseReceipt receipt;

    /** Also changes the driver, as long as the parcel is not collected. */
    public void giveTo(Driver newDriver) {
        checkPlanned();
        driver = newDriver;
    }

    /** After a missed visit. */
    public void planVisit(LocalDate day, HalfDay newHalfDay) {
        if (state != CollectionState.TO_CALL_AGAIN) {
            throw new ShipmentConflictException("No new visit is expected for this request");
        }
        visitDay = day;
        halfDay = newHalfDay;
        planWithoutDriver();
    }

    public void cancel(Instant now) {
        if (isFinished()) {
            throw new ShipmentConflictException("This request is already finished");
        }
        close(ClosingReason.CANCELED_BY_SENDER, now);
    }

    public void collect(Shipment collected, Instant now) {
        checkPlanned();
        shipment = collected;
        finish(CollectionState.COLLECTED, now);
    }

    public void failVisit(VisitFailure reason, int maxVisits, Instant now) {
        checkPlanned();
        switch (reason) {
            case NOBODY_HOME, NO_ANSWER -> missVisit(maxVisits, now);
            case TOO_HEAVY -> leaveToAVan();
            case SENDER_REFUSES -> close(ClosingReason.SENDER_REFUSED, now);
            case ID_MISMATCH -> close(ClosingReason.ID_MISMATCH, now);
        }
    }

    public void receive(Dispatcher dispatcher, Instant now) {
        receipt = new WarehouseReceipt(now, dispatcher.id(), dispatcher.name());
    }

    public void checkPlanned() {
        if (state != CollectionState.PLANNED) {
            throw new ShipmentConflictException("No visit is planned for this request now");
        }
    }

    public boolean isCollected() {
        return state == CollectionState.COLLECTED;
    }

    public boolean isPlannedIn(String cityCode) {
        return state == CollectionState.PLANNED && origin.cityCode().equals(cityCode);
    }

    public boolean isFinished() {
        return isCollected() || state == CollectionState.CLOSED;
    }

    /** What the sender paid to the driver. Only for COLLECTED. */
    public BigDecimal cash() {
        return shipment.getPrice().total();
    }

    public static BigDecimal totalCash(Collection<CollectionRequest> collected) {
        return collected.stream()
                .map(CollectionRequest::cash)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(Price.DECIMALS);
    }

    private void missVisit(int maxVisits, Instant now) {
        missedVisits++;
        if (missedVisits >= maxVisits) {
            close(ClosingReason.NOT_HOME, now);
        } else {
            state = CollectionState.TO_CALL_AGAIN;
        }
    }

    private void leaveToAVan() {
        if (driver.type() != DriverType.MOTORBIKE) {
            throw new InvalidShipmentException("TOO_HEAVY is only for a motorbike");
        }
        moreThan20Kg = true;
        planWithoutDriver();
    }

    private void planWithoutDriver() {
        state = CollectionState.PLANNED;
        driver = null;
    }

    private void close(ClosingReason reason, Instant now) {
        closingReason = reason;
        finish(CollectionState.CLOSED, now);
    }

    private void finish(CollectionState finalState, Instant now) {
        state = finalState;
        finishedAt = now;
    }
}
