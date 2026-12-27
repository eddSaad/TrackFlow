package com.TrackFlow.notification.services;

import com.TrackFlow.notification.clients.ShipmentReader;
import com.TrackFlow.notification.configuration.ShipmentEmailProperties;
import com.TrackFlow.notification.dtos.clients.ShipmentEmailData;
import com.TrackFlow.notification.emails.Email;
import com.TrackFlow.notification.emails.EmailType;
import com.TrackFlow.notification.emails.ShipmentEmailWriter;
import com.TrackFlow.notification.events.ShipmentStatusChangedEvent;
import com.TrackFlow.notification.senders.EmailSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;

/** Sends the email of a new status, when it is still true. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShipmentEmailService {

    private final ShipmentReader shipmentReader;
    private final ShipmentEmailWriter emailWriter;
    private final EmailSender emailSender;
    private final ShipmentEmailProperties properties;
    private final Clock clock;

    public void notify(ShipmentStatusChangedEvent event) {
        EmailType.of(event.newStatus()).ifPresent(type -> {
            if (isTooOld(event)) {
                logIgnored(event, "the event is too old");
                return;
            }
            send(type, event, shipmentReader.read(event.trackingNumber()));
        });
    }

    private void send(EmailType type, ShipmentStatusChangedEvent event, ShipmentEmailData shipment) {
        String address = type.receiver(shipment).email();
        if (!isStillTrue(event, shipment)) {
            logIgnored(event, "the shipment changed since");
        } else if (address == null || address.isBlank()) {
            logIgnored(event, "no email address");
        } else {
            Email email = emailWriter.write(type, shipment);
            emailSender.send(address, email.subject(), email.text(), email.html());
            log.info("Email {} sent for the shipment {}", type, event.trackingNumber());
        }
    }

    private boolean isTooOld(ShipmentStatusChangedEvent event) {
        return event.occurredAt().isBefore(clock.instant().minus(properties.maxAge()));
    }

    /** The date too, because a parcel can go out for delivery several times. */
    private static boolean isStillTrue(ShipmentStatusChangedEvent event, ShipmentEmailData shipment) {
        // The database of shipment rounds the date
        boolean sameChange = !shipment.statusChangedAt().minusMillis(1).isAfter(event.occurredAt());
        return shipment.status() == event.newStatus() && sameChange && !shipment.givenBack();
    }

    private static void logIgnored(ShipmentStatusChangedEvent event, String reason) {
        log.info("No email {} for the shipment {}: {}", event.newStatus(), event.trackingNumber(), reason);
    }
}
