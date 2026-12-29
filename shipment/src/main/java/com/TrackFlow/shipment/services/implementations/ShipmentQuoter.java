package com.TrackFlow.shipment.services.implementations;

import com.TrackFlow.shipment.delivery.DeliveryDateCalculator;
import com.TrackFlow.shipment.entities.Price;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidShipmentException;
import com.TrackFlow.shipment.pricing.PriceCalculator;
import com.TrackFlow.shipment.services.implementations.RouteResolver.Route;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Same rules, price and date for the quote and for the creation. */
@Component
@RequiredArgsConstructor
public class ShipmentQuoter {

    private final RouteResolver routeResolver;
    private final PriceCalculator priceCalculator;
    private final DeliveryDateCalculator deliveryDateCalculator;

    public Quote quote(UUID originAgencyId, UUID destinationAgencyId, DeliveryMode mode, BigDecimal weightKg,
                       boolean collectedAtHome) {
        Route route = checkRoute(originAgencyId, destinationAgencyId, mode);
        return new Quote(
                route,
                priceCalculator.calculate(route.distanceKm(), weightKg, mode, collectedAtHome),
                deliveryDateCalculator.calculate(route.distanceKm(), mode));
    }

    /** The rules that do not need the weight. */
    public Route checkRoute(UUID originAgencyId, UUID destinationAgencyId, DeliveryMode mode) {
        if (mode == DeliveryMode.AGENCY && originAgencyId.equals(destinationAgencyId)) {
            throw new InvalidShipmentException("The destination must be another agency when the delivery mode is AGENCY");
        }
        return routeResolver.resolve(originAgencyId, destinationAgencyId);
    }

    public record Quote(Route route, Price price, LocalDate expectedDeliveryDate) {
    }
}
