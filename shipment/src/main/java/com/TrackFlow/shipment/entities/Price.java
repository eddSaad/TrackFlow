package com.TrackFlow.shipment.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

/** Price in MAD. */
@Embeddable
public record Price(
        @Column(name = "price_base", nullable = false, precision = 10, scale = 2) BigDecimal base,
        @Column(name = "price_distance", nullable = false, precision = 10, scale = 2) BigDecimal distance,
        @Column(name = "price_extra_weight", nullable = false, precision = 10, scale = 2) BigDecimal extraWeight,
        @Column(name = "price_home_delivery", nullable = false, precision = 10, scale = 2) BigDecimal homeDelivery,
        @Column(name = "price_total", nullable = false, precision = 10, scale = 2) BigDecimal total
) {

    public static Price of(BigDecimal base, BigDecimal distance, BigDecimal extraWeight, BigDecimal homeDelivery) {
        return new Price(base, distance, extraWeight, homeDelivery,
                base.add(distance).add(extraWeight).add(homeDelivery));
    }
}
