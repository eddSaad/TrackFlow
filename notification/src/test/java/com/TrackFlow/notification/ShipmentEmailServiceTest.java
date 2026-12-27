package com.TrackFlow.notification;

import com.TrackFlow.notification.clients.ShipmentReader;
import com.TrackFlow.notification.configuration.ShipmentEmailProperties;
import com.TrackFlow.notification.emails.Email;
import com.TrackFlow.notification.emails.EmailType;
import com.TrackFlow.notification.emails.ShipmentEmailWriter;
import com.TrackFlow.notification.entities.ShipmentStatus;
import com.TrackFlow.notification.events.ShipmentStatusChangedEvent;
import com.TrackFlow.notification.senders.EmailSender;
import com.TrackFlow.notification.services.ShipmentEmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static com.TrackFlow.notification.TestShipment.with;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Which events send an email, and to whom. */
@ExtendWith(MockitoExtension.class)
class ShipmentEmailServiceTest {

    private static final String NUMBER = "TF-20261223-0000ABCD";
    private static final Instant NOW = Instant.parse("2026-12-26T15:00:00Z");
    private static final Instant CHANGED_AT = Instant.parse("2026-12-26T14:30:00.123456789Z");
    private static final ShipmentEmailProperties PROPERTIES =
            new ShipmentEmailProperties(Duration.ofHours(24), Duration.ofSeconds(10), ZoneId.of("Africa/Casablanca"));

    @Mock
    private ShipmentReader reader;
    @Mock
    private ShipmentEmailWriter writer;
    @Mock
    private EmailSender sender;
    private ShipmentEmailService service;

    @BeforeEach
    void prepare() {
        service = new ShipmentEmailService(reader, writer, sender, PROPERTIES, Clock.fixed(NOW, ZoneOffset.UTC));
        lenient().when(writer.write(any(), any())).thenReturn(new Email("subject", "text", "html"));
    }

    @ParameterizedTest
    @CsvSource({
            "IN_TRANSIT, hind@example.com", "OUT_FOR_DELIVERY, hind@example.com", "READY_TO_COLLECT, hind@example.com",
            "DELIVERED, client@example.com", "RETURNING, client@example.com", "RETURNED, client@example.com",
            "CANCELED, client@example.com"
    })
    void eachEmail_goesToTheRightPerson(ShipmentStatus status, String address) {
        when(reader.read(NUMBER)).thenReturn(with(status).changedAt(CHANGED_AT).build());

        notify(status, CHANGED_AT);

        verify(writer).write(any(EmailType.class), any());
        verify(sender).send(address, "subject", "text", "html");
    }

    @ParameterizedTest
    @EnumSource(value = ShipmentStatus.class, names = {"CREATED", "RECEIVED_AT_AGENCY", "AT_ORIGIN_WAREHOUSE",
            "AT_DESTINATION_WAREHOUSE", "DELIVERY_FAILED"})
    void theOtherStatuses_sendNothing(ShipmentStatus status) {
        notify(status, CHANGED_AT);

        verifyNoInteractions(reader, sender);
    }

    @Test
    void eventOlderThan24Hours_isIgnored_withoutAnyCall() {
        notify(ShipmentStatus.DELIVERED, NOW.minus(Duration.ofHours(24)).minusMillis(1));

        verifyNoInteractions(reader, sender);
    }

    @Test
    void eventOfExactly24Hours_isSent() {
        Instant changedAt = NOW.minus(Duration.ofHours(24));
        when(reader.read(NUMBER)).thenReturn(with(ShipmentStatus.DELIVERED).changedAt(changedAt).build());

        notify(ShipmentStatus.DELIVERED, changedAt);

        verify(sender).send(any(), any(), any(), any());
    }

    @Test
    void statusThatChangedSince_sendsNothing() {
        assertNothingSent(with(ShipmentStatus.AT_DESTINATION_WAREHOUSE).changedAt(NOW), ShipmentStatus.IN_TRANSIT);
    }

    /** The first try failed since, and the parcel is out for delivery again: that try has its own event. */
    @Test
    void sameStatusOfALaterTry_sendsNothing() {
        assertNothingSent(with(ShipmentStatus.OUT_FOR_DELIVERY).changedAt(NOW), ShipmentStatus.OUT_FOR_DELIVERY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-12-26T14:30:00.123456Z", "2026-12-26T14:30:00.123457Z"})
    void dateRoundedByTheDatabase_isTheSameChange(Instant saved) {
        when(reader.read(NUMBER)).thenReturn(with(ShipmentStatus.DELIVERED).changedAt(saved).build());

        notify(ShipmentStatus.DELIVERED, CHANGED_AT);

        verify(sender).send(any(), any(), any(), any());
    }

    @Test
    void parcelGivenBack_sendsNothing() {
        assertNothingSent(with(ShipmentStatus.RETURNED).changedAt(CHANGED_AT).givenBack(), ShipmentStatus.RETURNED);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " "})
    void noAddress_sendsNothing(String address) {
        assertNothingSent(with(ShipmentStatus.DELIVERED).changedAt(CHANGED_AT)
                .emails(address, TestShipment.RECIPIENT_EMAIL), ShipmentStatus.DELIVERED);
        assertNothingSent(with(ShipmentStatus.IN_TRANSIT).changedAt(CHANGED_AT)
                .emails(TestShipment.SENDER_EMAIL, address), ShipmentStatus.IN_TRANSIT);
    }

    private void assertNothingSent(TestShipment shipment, ShipmentStatus eventStatus) {
        when(reader.read(NUMBER)).thenReturn(shipment.build());

        notify(eventStatus, CHANGED_AT);

        verifyNoInteractions(sender);
    }

    private void notify(ShipmentStatus status, Instant occurredAt) {
        service.notify(new ShipmentStatusChangedEvent(NUMBER, status, occurredAt));
    }
}
