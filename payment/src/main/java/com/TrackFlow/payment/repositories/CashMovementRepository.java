package com.TrackFlow.payment.repositories;

import com.TrackFlow.payment.entities.CashMovement;
import com.TrackFlow.payment.entities.enums.CashType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Without any method to update or delete. The cash of the day never has what the drivers collected at home. */
public interface CashMovementRepository extends Repository<CashMovement, UUID> {

    void save(CashMovement movement);

    boolean existsById(UUID id);

    @Query("""
            SELECT m FROM CashMovement m
            WHERE m.agencyId = :agencyId AND m.occurredAt >= :start AND m.occurredAt < :end
              AND m.type <> COLLECTED_AT_HOME
            ORDER BY m.occurredAt DESC, m.id""")
    List<CashMovement> findByAgency(UUID agencyId, Instant start, Instant end);

    @Query("""
            SELECT m FROM CashMovement m
            WHERE m.agencyId = :agencyId AND m.agentId = :agentId AND m.occurredAt >= :start AND m.occurredAt < :end
              AND m.type <> COLLECTED_AT_HOME
            ORDER BY m.occurredAt DESC, m.id""")
    List<CashMovement> findByAgent(UUID agencyId, UUID agentId, Instant start, Instant end);

    /** With what the drivers collected at home. */
    @Query("""
            SELECT m.agencyId AS agencyId, m.type AS type, SUM(m.amount) AS amount FROM CashMovement m
            WHERE m.occurredAt >= :start AND m.occurredAt < :end
            GROUP BY m.agencyId, m.type
            ORDER BY m.agencyId""")
    List<AgencyCash> sumByAgencyAndType(Instant start, Instant end);

    interface AgencyCash {

        UUID getAgencyId();

        CashType getType();

        BigDecimal getAmount();
    }
}
