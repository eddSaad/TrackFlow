package com.TrackFlow.identity.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/** Code sent by email to choose a password. Only the last code of a user can be used. */
@Entity
@Table(name = "password_codes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PasswordCode {

    private static final int MAX_WRONG_TRIES = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 100)
    private String codeHash;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int wrongTries;

    @Column(nullable = false)
    private boolean used;

    public PasswordCode(User user, String codeHash, Instant createdAt, Instant expiresAt) {
        this.user = user;
        this.codeHash = codeHash;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public boolean isUsable(Instant now) {
        return !used && wrongTries < MAX_WRONG_TRIES && expiresAt.isAfter(now);
    }

    public void addWrongTry() {
        wrongTries++;
    }

    public void markUsed() {
        used = true;
    }
}
