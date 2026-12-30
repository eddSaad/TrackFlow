package com.TrackFlow.shipment.statistics;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.response.StatisticsResponse;
import com.TrackFlow.shipment.dtos.response.StatisticsResponse.City;
import com.TrackFlow.shipment.dtos.response.StatisticsResponse.Day;
import com.TrackFlow.shipment.dtos.response.StatisticsResponse.Numbers;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidPeriodException;
import com.TrackFlow.shipment.repositories.DeliveryTryRepository;
import com.TrackFlow.shipment.repositories.DeliveryTryRepository.CityTries;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import com.TrackFlow.shipment.repositories.ShipmentRepository.NewParcel;
import com.TrackFlow.shipment.repositories.ShipmentStatusHistoryRepository;
import com.TrackFlow.shipment.repositories.ShipmentStatusHistoryRepository.Delivery;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;

/**
 * The numbers of a period for the admin.
 * The days are grouped here, because each database has its own functions for a day in a time zone.
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class StatisticsService {

    private static final int MAX_DAYS = 31;

    private final ShipmentRepository shipmentRepository;
    private final ShipmentStatusHistoryRepository statusHistoryRepository;
    private final DeliveryTryRepository deliveryTryRepository;
    private final DeliveryClock clock;

    /** Both days are included. */
    @Transactional(readOnly = true)
    public StatisticsResponse get(LocalDate from, LocalDate to) {
        checkPeriod(from, to);
        Instant start = clock.startOf(from);
        Instant end = clock.startOf(to.plusDays(1));
        List<NewParcel> newParcels = shipmentRepository.findNewParcels(start, end);
        List<Delivery> deliveries = statusHistoryRepository.findDeliveries(start, end);
        List<CityTries> tries = deliveryTryRepository.countFinishedByCity(start, end);
        return new StatisticsResponse(from, to, numbers(newParcels.size(), deliveries, tries),
                days(from, to, newParcels), cities(newParcels, deliveries, tries));
    }

    private void checkPeriod(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new InvalidPeriodException("The first day is after the last day");
        }
        if (to.isAfter(clock.today())) {
            throw new InvalidPeriodException("The last day is in the future");
        }
        if (ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw new InvalidPeriodException("The period is longer than " + MAX_DAYS + " days");
        }
    }

    private List<Day> days(LocalDate from, LocalDate to, List<NewParcel> newParcels) {
        Map<LocalDate, Long> counts = newParcels.stream()
                .collect(groupingBy(parcel -> clock.dayOf(parcel.getCreatedAt()), counting()));
        return from.datesUntil(to.plusDays(1))
                .map(day -> new Day(day, counts.getOrDefault(day, 0L)))
                .toList();
    }

    private static List<City> cities(List<NewParcel> newParcels, List<Delivery> deliveries, List<CityTries> tries) {
        Map<String, Long> newParcelsOf = newParcels.stream().collect(groupingBy(NewParcel::getCityCode, counting()));
        Map<String, List<Delivery>> deliveriesOf = deliveries.stream().collect(groupingBy(Delivery::getCityCode));
        Map<String, List<CityTries>> triesOf = tries.stream().collect(groupingBy(CityTries::getCityCode));
        return Stream.of(newParcelsOf, deliveriesOf, triesOf)
                .flatMap(numbers -> numbers.keySet().stream())
                .collect(Collectors.toCollection(TreeSet::new)).stream()
                .map(city -> new City(city, numbers(newParcelsOf.getOrDefault(city, 0L),
                        deliveriesOf.getOrDefault(city, List.of()), triesOf.getOrDefault(city, List.of()))))
                .toList();
    }

    private static Numbers numbers(long newParcels, List<Delivery> deliveries, List<CityTries> tries) {
        return new Numbers(newParcels, deliveries.size(),
                tries.stream().mapToLong(CityTries::getTries).sum(),
                tries.stream().mapToLong(CityTries::getDeliveries).sum(),
                averageHours(deliveries));
    }

    private static BigDecimal averageHours(List<Delivery> deliveries) {
        if (deliveries.isEmpty()) {
            return null;
        }
        Duration total = deliveries.stream()
                .map(delivery -> Duration.between(delivery.getCreatedAt(), delivery.getDeliveredAt()))
                .reduce(Duration.ZERO, Duration::plus);
        return BigDecimal.valueOf(total.toMillis())
                .divide(BigDecimal.valueOf(Duration.ofHours(deliveries.size()).toMillis()), 1, RoundingMode.HALF_UP);
    }
}
