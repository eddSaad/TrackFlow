package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.AgentAction;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidStatusTransitionException;
import com.TrackFlow.shipment.security.Agent;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_shipment_request_id", columnNames = "request_id"))
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Shipment {

    @Id
    @Column(name = "tracking_number", length = 20, updatable = false)
    private String trackingNumber;

    /** Chosen by the client: the same request sent twice gives one shipment. */
    @Column(nullable = false, updatable = false)
    private UUID requestId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ShipmentStatus status;

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Column(nullable = false)
    private UUID customerId;

    @Column(nullable = false, length = 201)
    private String senderName;

    @Column(nullable = false, length = 20)
    private String senderPhone;

    @Embedded
    private Recipient recipient;

    @Embedded
    @AttributeOverride(name = "agencyId", column = @Column(name = "origin_agency_id", nullable = false))
    @AttributeOverride(name = "agencyName", column = @Column(name = "origin_agency_name", nullable = false, length = 100))
    @AttributeOverride(name = "cityCode", column = @Column(name = "origin_city_code", nullable = false, length = 10))
    private AgencySnapshot origin;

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

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(nullable = false)
    private int distanceKm;

    @Column(nullable = false)
    private LocalDate expectedDeliveryDate;

    @Embedded
    private Price price;

    @Column(nullable = false, updatable = false)
    private UUID createdById;

    @Builder.Default
    @OneToMany(mappedBy = "shipment", cascade = CascadeType.ALL)
    private List<ShipmentStatusHistory> statusHistory = new ArrayList<>();

    public boolean isFromAgencyOf(Agent agent) {
        return origin.agencyId().equals(agent.agencyId());
    }

    public List<AgentAction> allowedActions(Agent agent) {
        boolean cancelable = isFromAgencyOf(agent) && status.canTransitionTo(ShipmentStatus.CANCELED);
        return cancelable ? List.of(AgentAction.CANCEL) : List.of();
    }

    /** Sets the first status. */
    public ShipmentStatusHistory start(ShipmentStatus first, StatusChange change) {
        return record(null, first, change);
    }

    public ShipmentStatusHistory moveTo(ShipmentStatus next, StatusChange change) {
        if (!status.canTransitionTo(next)) {
            throw new InvalidStatusTransitionException("Invalid status transition: " + status + " -> " + next);
        }
        return record(status, next, change);
    }

    private ShipmentStatusHistory record(ShipmentStatus previous, ShipmentStatus next, StatusChange change) {
        status = next;
        ShipmentStatusHistory line = new ShipmentStatusHistory(this, previous, next, change);
        statusHistory.add(line);
        return line;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
