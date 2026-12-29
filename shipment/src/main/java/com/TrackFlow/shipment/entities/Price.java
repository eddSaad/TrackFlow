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
        @Column(name = "price_home_collection", precision = 10, scale = 2) BigDecimal homeCollection,
        @Column(name = "price_total", nullable = false, precision = 10, scale = 2) BigDecimal total
) {

    static final int DECIMALS = 2;

    // Also for the amounts read from the database, because Oracle does not keep the zeros at the end.
    // The home collection is null in the shipments created before this column.
    public Price {
        base = base.setScale(DECIMALS);
        distance = distance.setScale(DECIMALS);
        extraWeight = extraWeight.setScale(DECIMALS);
        homeDelivery = homeDelivery.setScale(DECIMALS);
        homeCollection = (homeCollection == null ? BigDecimal.ZERO : homeCollection).setScale(DECIMALS);
        total = total.setScale(DECIMALS);
    }

    public static Price of(BigDecimal base, BigDecimal distance, BigDecimal extraWeight,
                           BigDecimal homeDelivery, BigDecimal homeCollection) {
        return new Price(base, distance, extraWeight, homeDelivery, homeCollection,
                base.add(distance).add(extraWeight).add(homeDelivery).add(homeCollection));
    }

    /** What the sender pays to take back a parcel that was not delivered. */
    BigDecimal returnFee() {
        return base.add(distance);
    }

    /** The home collection is done, and the transport to the warehouse too: they are not paid back. Never below 0. */
    BigDecimal refundAtWarehouse(BigDecimal warehouseCancelFee) {
        return total.subtract(homeCollection).subtract(warehouseCancelFee).max(BigDecimal.ZERO).setScale(DECIMALS);
    }
}
