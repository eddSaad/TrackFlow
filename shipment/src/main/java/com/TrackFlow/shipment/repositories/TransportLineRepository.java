package com.TrackFlow.shipment.repositories;

import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.TransportLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** The lines are read with their shipments, always in the same order. */
public interface TransportLineRepository extends JpaRepository<TransportLine, UUID> {

    @Query("""
            SELECT l FROM TransportLine l JOIN FETCH l.shipment s
            WHERE l.transport IN :transports
            ORDER BY s.trackingNumber""")
    List<TransportLine> findByTransports(Collection<Transport> transports);

    @Query("""
            SELECT l FROM TransportLine l JOIN FETCH l.shipment s
            WHERE l.transport IN :transports AND l.confirmedAt IS NULL
            ORDER BY s.trackingNumber""")
    List<TransportLine> findUnconfirmedByTransports(Collection<Transport> transports);

    /** The parcels on the road to this agency. */
    @Query("""
            SELECT l FROM TransportLine l JOIN FETCH l.shipment s
            WHERE l.agency.agencyId = :agencyId AND l.direction = TO_AGENCY AND l.confirmedAt IS NULL
            ORDER BY s.trackingNumber""")
    List<TransportLine> findUnconfirmedToAgency(UUID agencyId);
}
