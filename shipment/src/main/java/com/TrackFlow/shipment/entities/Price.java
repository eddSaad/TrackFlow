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

    static final int DECIMALS = 2;

    // Also for the amounts read from the database, because Oracle does not keep the zeros at the end
    public Price {
        base = base.setScale(DECIMALS);
        distance = distance.setScale(DECIMALS);
        extraWeight = extraWeight.setScale(DECIMALS);
        homeDelivery = homeDelivery.setScale(DECIMALS);
        total = total.setScale(DECIMALS);
    }

    public static Price of(BigDecimal base, BigDecimal distance, BigDecimal extraWeight, BigDecimal homeDelivery) {
        return new Price(base, distance, extraWeight, homeDelivery,
                base.add(distance).add(extraWeight).add(homeDelivery));
    }

    /** What the sender pays to take back a parcel that was not delivered. */
    BigDecimal returnFee() {
        return base.add(distance);
    }

    /** What is left of the price without this fee, never below 0. */
    BigDecimal totalWithout(BigDecimal fee) {
        return total.subtract(fee).max(BigDecimal.ZERO).setScale(DECIMALS);
    }
}
