package com.TrackFlow.shipment.dtos.response;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** The parcels of a period, without any personal data. The days include those without a new parcel. */
public record StatisticsResponse(LocalDate from, LocalDate to, Numbers total, List<Day> days, List<City> cities) {

    /**
     * @param homeTries            finished home delivery tries, except those that the driver had no time to do
     * @param homeDeliveries       the tries that ended with a delivery
     * @param averageDeliveryHours from the creation to the delivery, null without any delivery
     */
    public record Numbers(long newParcels, long delivered, long homeTries, long homeDeliveries,
                          BigDecimal averageDeliveryHours) {
    }

    public record Day(LocalDate day, long newParcels) {
    }

    public record City(String cityCode, @JsonUnwrapped Numbers numbers) {
    }
}
