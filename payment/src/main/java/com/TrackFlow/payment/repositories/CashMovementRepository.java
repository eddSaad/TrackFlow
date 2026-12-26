package com.TrackFlow.payment.repositories;

import com.TrackFlow.payment.entities.CashMovement;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Without any method to update or delete. */
public interface CashMovementRepository extends Repository<CashMovement, UUID> {

    void save(CashMovement movement);

    boolean existsById(UUID id);

    @Query("""
            SELECT m FROM CashMovement m
            WHERE m.agencyId = :agencyId AND m.occurredAt >= :start AND m.occurredAt < :end
            ORDER BY m.occurredAt DESC, m.id""")
    List<CashMovement> findByAgency(UUID agencyId, Instant start, Instant end);

    @Query("""
            SELECT m FROM CashMovement m
            WHERE m.agencyId = :agencyId AND m.agentId = :agentId AND m.occurredAt >= :start AND m.occurredAt < :end
            ORDER BY m.occurredAt DESC, m.id""")
    List<CashMovement> findByAgent(UUID agencyId, UUID agentId, Instant start, Instant end);
}
