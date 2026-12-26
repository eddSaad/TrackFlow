package com.TrackFlow.payment;

import java.util.UUID;

/** The JSON of the shipment service. */
final class CashEvents {

    private CashEvents() {
    }

    static String event(UUID eventId, String trackingNumber, String type, String amount, UUID agencyId, UUID agentId,
                        String agentName, String occurredAt) {
        return """
                {"eventId":"%s","trackingNumber":"%s","type":"%s","amount":%s,"agencyId":"%s","agentId":"%s",\
                "agentName":"%s","occurredAt":"%s"}"""
                .formatted(eventId, trackingNumber, type, amount, agencyId, agentId, agentName, occurredAt);
    }

    static String event(UUID eventId, String trackingNumber, String type, String amount) {
        return event(eventId, trackingNumber, type, amount, UUID.randomUUID(), UUID.randomUUID(), "Sara Agent",
                "2026-12-25T10:00:00Z");
    }
}
