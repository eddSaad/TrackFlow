package com.TrackFlow.shipment.delivery;

import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Expected delivery date of a shipment received now. Sundays do not count. */
@Component
@RequiredArgsConstructor
public class DeliveryDateCalculator {

    private final DeliveryProperties properties;
    private final Clock clock;

    public LocalDate calculate(int distanceKm, DeliveryMode mode) {
        LocalDate date = receptionDate();
        for (int day = 0; day < workingDays(distanceKm, mode); day++) {
            date = nextWorkingDay(date);
        }
        return date;
    }

    private int workingDays(int distanceKm, DeliveryMode mode) {
        return properties.preparationDays()
                + Math.ceilDiv(distanceKm, properties.kmPerDay())
                + (mode == DeliveryMode.HOME ? properties.homeDeliveryDays() : 0);
    }

    private LocalDate receptionDate() {
        LocalDateTime now = LocalDateTime.now(clock.withZone(properties.timeZone()));
        LocalDate today = now.toLocalDate();
        boolean tooLate = now.toLocalTime().isAfter(properties.lastReceptionTime());
        return tooLate || isSunday(today) ? nextWorkingDay(today) : today;
    }

    private LocalDate nextWorkingDay(LocalDate date) {
        LocalDate next = date.plusDays(1);
        return isSunday(next) ? next.plusDays(1) : next;
    }

    private boolean isSunday(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SUNDAY;
    }
}
