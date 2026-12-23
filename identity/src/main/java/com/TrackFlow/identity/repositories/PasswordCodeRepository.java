package com.TrackFlow.identity.repositories;

import com.TrackFlow.identity.entities.PasswordCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordCodeRepository extends JpaRepository<PasswordCode, UUID> {

    Optional<PasswordCode> findFirstByUserIdOrderByCreatedAtDesc(UUID userId);

    long countByUserIdAndCreatedAtAfter(UUID userId, Instant instant);
}
