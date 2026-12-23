package com.TrackFlow.identity.repositories;

import com.TrackFlow.identity.entities.RegistrationSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RegistrationSessionRepository extends JpaRepository<RegistrationSession, UUID> {

    /** Locked, so that simultaneous tries are all counted. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RegistrationSession> findWithLockById(UUID id);

    long countByCustomerIdAndCreatedAtAfter(UUID customerId, Instant instant);
}
