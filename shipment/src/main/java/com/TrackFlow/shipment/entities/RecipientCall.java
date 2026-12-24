package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.CallResult;
import com.TrackFlow.shipment.security.Agent;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/** A call of an agent to the recipient. It never changes the status of the shipment. */
@Entity
@Table(indexes = @Index(name = "ix_recipient_call_shipment", columnList = "shipment_id, called_at"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecipientCall {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shipment_id", nullable = false)
    private Shipment shipment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private CallResult result;

    @Column(length = 200)
    private String note;

    @Column(nullable = false)
    private UUID agentId;

    @Column(nullable = false, length = 201)
    private String agentName;

    @Column(nullable = false)
    private Instant calledAt;

    public RecipientCall(Shipment shipment, CallResult result, String note, Agent agent, Instant calledAt) {
        this.shipment = shipment;
        this.result = result;
        this.note = note;
        this.agentId = agent.id();
        this.agentName = agent.name();
        this.calledAt = calledAt;
    }
}
