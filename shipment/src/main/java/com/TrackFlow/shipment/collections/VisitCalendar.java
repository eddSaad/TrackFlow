package com.TrackFlow.shipment.collections;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.entities.enums.HalfDay;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidShipmentException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;

/** When a driver can visit a sender. */
@Component
@RequiredArgsConstructor
public class VisitCalendar {

    private final CollectionProperties properties;
    private final DeliveryClock clock;

    public void check(LocalDate day, HalfDay halfDay) {
        if (day.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new InvalidShipmentException("There is no visit on Sunday");
        }
        if (isOver(day, halfDay)) {
            throw new InvalidShipmentException("This visit time is already over");
        }
        if (day.isAfter(clock.today().plusDays(properties.maxDaysAhead()))) {
            throw new InvalidShipmentException(
                    "The visit must be in the next " + properties.maxDaysAhead() + " days");
        }
    }

    public boolean isOver(LocalDate day, HalfDay halfDay) {
        return !clock.now().isBefore(day.atTime(properties.endOf(halfDay)));
    }
}
