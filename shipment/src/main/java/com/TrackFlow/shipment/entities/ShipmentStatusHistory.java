package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.ShipmentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(indexes = {
        @Index(name = "ix_status_history_shipment", columnList = "shipment_id, changed_at"),
        @Index(name = "ix_status_history_status", columnList = "to_status, changed_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShipmentStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shipment_id", nullable = false)
    private Shipment shipment;

    /** Null for the first status. */
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private ShipmentStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ShipmentStatus toStatus;

    @Embedded
    private StatusChange change;

    ShipmentStatusHistory(Shipment shipment, ShipmentStatus fromStatus, ShipmentStatus toStatus, StatusChange change) {
        this.shipment = shipment;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.change = change;
    }
}
