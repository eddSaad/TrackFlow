package com.TrackFlow.notification;

import com.TrackFlow.notification.dtos.clients.ShipmentEmailData;
import com.TrackFlow.notification.dtos.clients.ShipmentEmailData.Agency;
import com.TrackFlow.notification.dtos.clients.ShipmentEmailData.Person;
import com.TrackFlow.notification.dtos.clients.ShipmentEmailData.Settlement;
import com.TrackFlow.notification.entities.DeliveryMode;
import com.TrackFlow.notification.entities.ReturnReason;
import com.TrackFlow.notification.entities.ShipmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Data of the shipment service for the tests: a parcel from Marrakech to Casablanca. */
class TestShipment {

    static final String SENDER_EMAIL = "client@example.com";
    static final String RECIPIENT_EMAIL = "hind@example.com";

    private final ShipmentStatus status;
    private String trackingNumber = "TF-20261223-0000ABCD";
    private Instant statusChangedAt = Instant.parse("2026-12-26T14:30:00Z");
    private DeliveryMode mode = DeliveryMode.AGENCY;
    private boolean atOriginAgency = true;
    private boolean givenBack;
    private Person sender = new Person("Omar Client", SENDER_EMAIL);
    private Person recipient = new Person("Hind Recipient", RECIPIENT_EMAIL);
    private String amount = "35.00";
    private ReturnReason returnReason;

    private TestShipment(ShipmentStatus status) {
        this.status = status;
    }

    static TestShipment with(ShipmentStatus status) {
        return new TestShipment(status);
    }

    TestShipment trackingNumber(String value) {
        trackingNumber = value;
        return this;
    }

    TestShipment changedAt(Instant value) {
        statusChangedAt = value;
        return this;
    }

    TestShipment home() {
        mode = DeliveryMode.HOME;
        return this;
    }

    TestShipment atWarehouse() {
        atOriginAgency = false;
        return this;
    }

    TestShipment givenBack() {
        givenBack = true;
        return this;
    }

    TestShipment names(String senderName, String recipientName) {
        sender = new Person(senderName, sender.email());
        recipient = new Person(recipientName, recipient.email());
        return this;
    }

    TestShipment emails(String senderEmail, String recipientEmail) {
        sender = new Person(sender.name(), senderEmail);
        recipient = new Person(recipient.name(), recipientEmail);
        return this;
    }

    TestShipment amount(String value) {
        amount = value;
        return this;
    }

    TestShipment returnReason(ReturnReason value) {
        returnReason = value;
        return this;
    }

    ShipmentEmailData build() {
        return new ShipmentEmailData(trackingNumber, status, statusChangedAt, mode,
                LocalDate.of(2026, 12, 26), LocalDate.of(2027, 1, 10), atOriginAgency, givenBack, sender, recipient,
                new Agency("Guéliz", "Marrakech", "مراكش", "1 rue de l'Exemple", "+212500000001"),
                new Agency("Maârif", "Casablanca", "الدار البيضاء", "2 rue de l'Exemple", "+212500000002"),
                new Settlement(new BigDecimal(amount)), returnReason);
    }
}
