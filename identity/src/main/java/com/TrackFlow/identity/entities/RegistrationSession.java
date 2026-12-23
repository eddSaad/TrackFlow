package com.TrackFlow.identity.entities;

import com.TrackFlow.identity.dtos.clients.noification.ContactChannel;
import com.TrackFlow.identity.entities.enums.RegistrationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "registration_sessions")
@Getter
@Setter
@NoArgsConstructor
public class RegistrationSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegistrationStatus status;

    @Enumerated(EnumType.STRING)
    private ContactChannel channel;

    @Column(length = 100)
    private String codeHash;

    private Instant codeExpiresAt;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant lastCodeSentAt;

    @Column(nullable = false)
    @ColumnDefault("0")
    private int codesSent;

    @Column(nullable = false)
    @ColumnDefault("0")
    private int wrongContacts;

    @Column(nullable = false)
    @ColumnDefault("0")
    private int wrongCodes;
}