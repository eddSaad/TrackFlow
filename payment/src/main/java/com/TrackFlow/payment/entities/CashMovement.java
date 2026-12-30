package com.TrackFlow.payment.entities;

import com.TrackFlow.payment.entities.enums.CashType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Cash received or given back at an agency, or received by a driver at the home of a sender. Never updated and never deleted. */
@Entity
@Immutable
@Table(indexes = {
        @Index(name = "ix_cash_movement_agency", columnList = "agency_id, occurred_at"),
        @Index(name = "ix_cash_movement_agent", columnList = "agency_id, agent_id, occurred_at"),
        @Index(name = "ix_cash_movement_occurred", columnList = "occurred_at")
})
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CashMovement implements Persistable<UUID> {

    /** The id of the event, so that an event received twice is saved once. */
    @Id
    private UUID id;

    @Column(nullable = false, length = 20)
    private String trackingNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CashType type;

    /** In MAD, always positive. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private UUID agencyId;

    @Column(nullable = false)
    private UUID agentId;

    @Column(nullable = false, length = 201)
    private String agentName;

    @Column(nullable = false)
    private Instant occurredAt;

    /** Always inserted: with an id that already exists, the database refuses it instead of changing the first one. */
    @Override
    public boolean isNew() {
        return true;
    }
}
