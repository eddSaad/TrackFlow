package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.DeliveryResult;
import com.TrackFlow.shipment.entities.enums.FailureReason;
import com.TrackFlow.shipment.entities.enums.ReceivedBy;
import com.TrackFlow.shipment.security.Dispatcher;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * One try to deliver a parcel at home. It is open until the parcel is delivered, back at the warehouse or canceled.
 * It has no version of its own: each change also changes the version of its parcel.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_delivery_try_open", columnNames = "open_tracking_number"),
        indexes = {
                @Index(name = "ix_delivery_try_city", columnList = "city_code, open_tracking_number"),
                @Index(name = "ix_delivery_try_driver", columnList = "driver_id, open_tracking_number"),
                @Index(name = "ix_delivery_try_shipment", columnList = "shipment_id, given_at"),
                @Index(name = "ix_delivery_try_finished", columnList = "finished_at")
        })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DeliveryTry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shipment_id", nullable = false)
    private Shipment shipment;

    /** The parcel while the try is open, then null: the database refuses a second open try. */
    @Column(length = 20)
    private String openTrackingNumber;

    /** The city of the dispatcher and of the driver. */
    @Column(nullable = false, length = 10)
    private String cityCode;

    @Column(nullable = false)
    private UUID driverId;

    @Column(nullable = false, length = 201)
    private String driverName;

    @Column(nullable = false)
    private Instant givenAt;

    @Column(nullable = false)
    private UUID givenById;

    @Column(nullable = false, length = 201)
    private String givenByName;

    /** Null until the driver takes the parcel. */
    private Instant takenAt;

    private Instant finishedAt;

    /** Null until the try is finished. */
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private DeliveryResult result;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private FailureReason failureReason;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private ReceivedBy receivedBy;

    @Column(length = 200)
    private String receivedByName;

    /** When a parcel that was not delivered is confirmed at the warehouse. */
    private Instant returnedAt;

    private UUID returnConfirmedById;

    @Column(length = 201)
    private String returnConfirmedByName;

    public DeliveryTry(Shipment shipment, Driver driver, Dispatcher dispatcher, Instant now) {
        this.shipment = shipment;
        openTrackingNumber = shipment.getTrackingNumber();
        cityCode = dispatcher.cityCode();
        giveTo(driver, dispatcher, now);
    }

    /** Also changes the driver, as long as he has not taken the parcel. */
    public void giveTo(Driver driver, Dispatcher dispatcher, Instant now) {
        driverId = driver.id();
        driverName = driver.name();
        givenAt = now;
        givenById = dispatcher.id();
        givenByName = dispatcher.name();
    }

    /** The driver has the parcel and must deliver it. */
    public boolean isOut() {
        return takenAt != null && finishedAt == null;
    }

    /** The driver still has a parcel that he could not deliver. */
    public boolean isToBringBack() {
        return result == DeliveryResult.FAILED && returnedAt == null;
    }

    public void take(Instant now) {
        takenAt = now;
    }

    public void deliver(ReceivedBy person, String personName, Instant now) {
        finish(DeliveryResult.DELIVERED, now);
        receivedBy = person;
        receivedByName = personName;
        close();
    }

    public void fail(FailureReason reason, Instant now) {
        finish(DeliveryResult.FAILED, now);
        failureReason = reason;
    }

    public void confirmReturn(Dispatcher dispatcher, Instant now) {
        returnedAt = now;
        returnConfirmedById = dispatcher.id();
        returnConfirmedByName = dispatcher.name();
        close();
    }

    /** Ends the try without a result: also when the parcel is canceled before the driver takes it. */
    public void close() {
        openTrackingNumber = null;
    }

    private void finish(DeliveryResult newResult, Instant now) {
        result = newResult;
        finishedAt = now;
    }
}
