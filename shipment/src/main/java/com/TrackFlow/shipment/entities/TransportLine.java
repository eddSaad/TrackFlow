package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.LineDirection;
import com.TrackFlow.shipment.security.Employee;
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
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/** One parcel in a transport. A parcel has at most one line that is not confirmed: it is then ON_ROAD. */
@Entity
@Table(indexes = {
        @Index(name = "ix_transport_line_transport", columnList = "transport_id"),
        @Index(name = "ix_transport_line_shipment", columnList = "shipment_id"),
        @Index(name = "ix_transport_line_agency", columnList = "agency_id, confirmed_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TransportLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** An agent can confirm the parcel while the dispatcher marks it as missing. */
    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transport_id", nullable = false)
    private Transport transport;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shipment_id", nullable = false)
    private Shipment shipment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private LineDirection direction;

    /** Null for a TRIP. */
    @Embedded
    private AgencySnapshot agency;

    @Column(nullable = false)
    private Instant loadedAt;

    private Instant confirmedAt;

    private UUID confirmedById;

    @Column(length = 201)
    private String confirmedByName;

    /** Kept when the parcel is found and confirmed later. */
    private Instant missingSince;

    public TransportLine(Transport transport, Shipment shipment, LineDirection direction, AgencySnapshot agency,
                         Instant loadedAt) {
        this.transport = transport;
        this.shipment = shipment;
        this.direction = direction;
        this.agency = agency;
        this.loadedAt = loadedAt;
    }

    public boolean isMissing() {
        return missingSince != null && confirmedAt == null;
    }

    public void confirm(Employee employee, Instant now) {
        confirmedAt = now;
        confirmedById = employee.id();
        confirmedByName = employee.name();
    }

    public void markMissing(Instant now) {
        if (missingSince == null) {
            missingSince = now;
        }
    }
}
