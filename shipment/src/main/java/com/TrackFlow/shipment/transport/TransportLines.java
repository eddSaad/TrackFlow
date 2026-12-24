package com.TrackFlow.shipment.transport;

import com.TrackFlow.shipment.entities.Transport;
import com.TrackFlow.shipment.entities.TransportLine;
import com.TrackFlow.shipment.repositories.TransportLineRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads the lines of several transports with one query. */
@Component
@RequiredArgsConstructor
public class TransportLines {

    private final TransportLineRepository lineRepository;

    public Map<Transport, List<TransportLine>> of(List<Transport> transports) {
        return byTransport(transports, lineRepository.findByTransports(transports));
    }

    public Map<Transport, List<TransportLine>> unconfirmedOf(List<Transport> transports) {
        return byTransport(transports, lineRepository.findUnconfirmedByTransports(transports));
    }

    /** In the order of the transports, with an empty list for a transport without line. */
    private Map<Transport, List<TransportLine>> byTransport(List<Transport> transports, List<TransportLine> lines) {
        Map<Transport, List<TransportLine>> result = new LinkedHashMap<>();
        transports.forEach(transport -> result.put(transport, new ArrayList<>()));
        lines.forEach(line -> result.get(line.getTransport()).add(line));
        return result;
    }
}
