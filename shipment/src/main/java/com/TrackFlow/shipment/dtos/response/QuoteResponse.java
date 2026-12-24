package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Price;

import java.time.LocalDate;

public record QuoteResponse(int distanceKm, Price price, LocalDate expectedDeliveryDate) {
}
