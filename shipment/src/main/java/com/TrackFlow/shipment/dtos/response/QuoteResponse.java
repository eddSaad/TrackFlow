package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Price;
import com.TrackFlow.shipment.services.implementations.ShipmentQuoter.Quote;

import java.time.LocalDate;

public record QuoteResponse(int distanceKm, Price price, LocalDate expectedDeliveryDate) {

    public static QuoteResponse from(Quote quote) {
        return new QuoteResponse(quote.route().distanceKm(), quote.price(), quote.expectedDeliveryDate());
    }
}
