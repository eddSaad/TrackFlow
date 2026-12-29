package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.IdType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.util.UUID;

/** Copy of the sender when he asked for a collection. The email is null when he has none. */
@Embeddable
public record Sender(
        @Column(name = "customer_id", nullable = false) UUID customerId,
        @Column(name = "sender_name", nullable = false, length = 201) String name,
        @Column(name = "sender_phone", nullable = false, length = 20) String phone,
        @Column(name = "sender_email") String email,
        @Enumerated(EnumType.STRING) @Column(name = "sender_id_type", nullable = false, length = 10) IdType idType,
        @Column(name = "sender_id_number", nullable = false, length = 30) String idNumber
) {

    /** Without personal data. */
    @Override
    public String toString() {
        return "Sender[customerId=" + customerId + "]";
    }
}
