package com.TrackFlow.shipment.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record Recipient(
        @Column(name = "recipient_name", nullable = false, length = 200) String name,
        @Column(name = "recipient_phone", nullable = false, length = 16) String phone,
        @Column(name = "recipient_email") String email
) {
}
