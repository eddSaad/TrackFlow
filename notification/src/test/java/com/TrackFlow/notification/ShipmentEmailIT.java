package com.TrackFlow.notification;

import com.TrackFlow.notification.clients.ShipmentClient;
import com.TrackFlow.notification.entities.ShipmentStatus;
import com.TrackFlow.notification.exceptions.AddressRefusedException;
import com.TrackFlow.notification.senders.EmailSender;
import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetup;
import feign.FeignException;
import feign.Request;
import feign.Response;
import jakarta.mail.internet.MimeMessage;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.net.ServerSocket;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static com.TrackFlow.notification.TestShipment.RECIPIENT_EMAIL;
import static com.TrackFlow.notification.TestShipment.SENDER_EMAIL;
import static com.TrackFlow.notification.TestShipment.with;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** With a real Kafka and a fake mail server. Run it with ./mvnw test -Dtest=ShipmentEmailIT */
@SpringBootTest(properties = {"spring.kafka.listener.auto-startup=true", "spring.kafka.admin.auto-create=true",
        "notification.shipment-emails.retry-interval=200ms"})
@ActiveProfiles("test")
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class ShipmentEmailIT {

    private static final String TOPIC = "shipment.status-changed";
    private static final Duration MAX_WAIT = Duration.ofSeconds(20);
    private static final int MAIL_PORT = freePort();

    private static GreenMail mailServer = startMailServer();

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("apache/kafka:3.8.0"));

    @TestConfiguration
    static class ClockConfiguration {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock();
        }
    }

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
    @Autowired
    private MutableClock clock;
    @MockitoBean
    private ShipmentClient shipmentClient;
    @MockitoSpyBean
    private EmailSender emailSender;

    private final String number = "TF-IT-" + UUID.randomUUID();
    private final Instant changedAt = Instant.now();

    @DynamicPropertySource
    static void useTheMailServer(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.port", () -> MAIL_PORT);
    }

    @BeforeEach
    void prepare() {
        clock.reset();
        mailServer.reset();
    }

    @AfterAll
    static void stopMailServer() {
        mailServer.stop();
    }

    @Test
    void email_hasItsTwoVersions_andItsSubjectInTwoLanguages() throws Exception {
        when(shipmentClient.getEmailData(number)).thenReturn(shipment(ShipmentStatus.READY_TO_COLLECT).build());

        send(ShipmentStatus.READY_TO_COLLECT);

        MimeMessage email = onlyEmail();
        assertThat(email.getAllRecipients()).extracting(Object::toString).containsExactly(RECIPIENT_EMAIL);
        assertThat(email.getSubject()).isEqualTo("Votre colis est prêt à retirer | طردك جاهز للاستلام");
        String raw = GreenMailUtil.getWholeMessage(email);
        assertThat(raw).contains("multipart/alternative", "text/plain; charset=UTF-8", "text/html;charset=UTF-8");
        assertThat(deadLetters(Duration.ofSeconds(2))).isEmpty();
    }

    /** 6 failures: more than what the other errors can have. */
    @Test
    void shipmentUnavailable_makesTheEventWait(CapturedOutput output) {
        when(shipmentClient.getEmailData(number))
                .thenThrow(answer(503), answer(503), answer(503), answer(503), answer(503), answer(504))
                .thenReturn(shipment(ShipmentStatus.DELIVERED).build());

        send(ShipmentStatus.DELIVERED);

        onlyEmail();
        verify(shipmentClient, times(7)).getEmailData(number);
        assertThat(deadLetters(Duration.ofSeconds(2))).isEmpty();
        assertThat(output).contains(number + " will be tried again: ShipmentServiceUnavailableException");
    }

    @Test
    void mailServerStopped_thenStarted_receivesTheEmail(CapturedOutput output) {
        when(shipmentClient.getEmailData(number)).thenReturn(shipment(ShipmentStatus.DELIVERED).build());
        mailServer.stop();

        send(ShipmentStatus.DELIVERED);
        verify(shipmentClient, timeout(MAX_WAIT.toMillis()).atLeast(6)).getEmailData(number);
        mailServer = startMailServer();

        onlyEmail();
        assertThat(deadLetters(Duration.ofSeconds(2))).isEmpty();
        assertNoPersonalData(output);
    }

    @Test
    void newTries_endWhenTheEventIs24HoursOld() {
        when(shipmentClient.getEmailData(number)).thenThrow(answer(503));
        send(ShipmentStatus.DELIVERED);
        verify(shipmentClient, timeout(MAX_WAIT.toMillis()).atLeast(5)).getEmailData(number);

        clock.forward(Duration.ofHours(24));

        assertTheNextEventIsHandled();
        assertThat(deadLetters(Duration.ofSeconds(2))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"not json", "{}", "null",
            "{\"trackingNumber\":\"TF-1\",\"newStatus\":\"LOST\",\"occurredAt\":\"2026-12-26T14:30:00Z\"}",
            "{\"trackingNumber\":\"TF-1\",\"newStatus\":\"DELIVERED\"}"})
    void invalidEvent_goesUnchangedToTheDeadLetterTopic(String event) {
        kafkaTemplate.send(TOPIC, number, event);

        assertThat(deadLetters(MAX_WAIT)).extracting(ConsumerRecord::value).containsExactly(event);
    }

    @Test
    void unknownShipment_goesAtOnceToTheDeadLetterTopic() {
        when(shipmentClient.getEmailData(number)).thenThrow(answer(404));

        send(ShipmentStatus.DELIVERED);

        assertThat(deadLetters(MAX_WAIT)).hasSize(1);
        verify(shipmentClient, times(1)).getEmailData(number);
    }

    @Test
    void addressRefusedByTheMailServer_goesAtOnceToTheDeadLetterTopic() {
        when(shipmentClient.getEmailData(number)).thenReturn(shipment(ShipmentStatus.DELIVERED).build());
        doThrow(new AddressRefusedException()).when(emailSender).send(any(), any(), any(), any());

        send(ShipmentStatus.DELIVERED);

        assertThat(deadLetters(MAX_WAIT)).hasSize(1);
        verify(emailSender, times(1)).send(any(), any(), any(), any());
    }

    @Test
    void otherError_isTriedAgainThreeTimes_thenGoesToTheDeadLetterTopic(CapturedOutput output) {
        when(shipmentClient.getEmailData(number)).thenReturn(shipment(ShipmentStatus.DELIVERED).build());
        doThrow(new IllegalStateException("bug with " + SENDER_EMAIL + " of Omar Client"))
                .when(emailSender).send(any(), any(), any(), any());

        send(ShipmentStatus.DELIVERED);

        List<ConsumerRecord<String, String>> deadLetters = deadLetters(MAX_WAIT);
        assertThat(deadLetters).hasSize(1);
        verify(emailSender, times(4)).send(any(), any(), any(), any());
        assertThat(output).contains("Event sent to the dead-letter topic: " + number + ", IllegalStateException");
        assertNoPersonalData(output);
        Stream<Header> headers = Arrays.stream(deadLetters.getFirst().headers().toArray());
        assertThat(headers.map(header -> new String(header.value())))
                .noneMatch(value -> value.contains(SENDER_EMAIL) || value.contains("Omar"));
    }

    // --- steps ---

    private TestShipment shipment(ShipmentStatus status) {
        return with(status).trackingNumber(number).changedAt(changedAt);
    }

    private void send(ShipmentStatus status) {
        send(number, status, changedAt);
    }

    /** The JSON of the shipment service, with the fields that are not used here. */
    private void send(String trackingNumber, ShipmentStatus status, Instant occurredAt) {
        kafkaTemplate.send(TOPIC, trackingNumber, """
                {"eventId":"%s","trackingNumber":"%s","customerId":"%s","previousStatus":"IN_TRANSIT",
                 "newStatus":"%s","placeType":"AGENCY","place":"Guéliz","cityCode":"MAR","changedByName":"Sara Agent",
                 "occurredAt":"%s","failureReason":null}"""
                .formatted(UUID.randomUUID(), trackingNumber, UUID.randomUUID(), status, occurredAt));
    }

    /** An event that was ignored does not block the topic. */
    private void assertTheNextEventIsHandled() {
        String next = number + "-next";
        Instant now = clock.instant();
        when(shipmentClient.getEmailData(next))
                .thenReturn(with(ShipmentStatus.DELIVERED).trackingNumber(next).changedAt(now).build());
        send(next, ShipmentStatus.DELIVERED, now);
        onlyEmail();
        verify(shipmentClient, atLeast(1)).getEmailData(next);
    }

    private static MimeMessage onlyEmail() {
        await().atMost(MAX_WAIT).untilAsserted(() -> assertThat(mailServer.getReceivedMessages()).hasSize(1));
        return mailServer.getReceivedMessages()[0];
    }

    private static void assertNoPersonalData(CapturedOutput output) {
        assertThat(output).doesNotContain(SENDER_EMAIL, RECIPIENT_EMAIL, "Omar", "Hind", "Sara Agent", "+2125");
    }

    /** Waits until this shipment has an event in the dead-letter topic of this service, or until the end of the time. */
    private List<ConsumerRecord<String, String>> deadLetters(Duration maxWait) {
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(Map.of(
                "bootstrap.servers", kafka.getBootstrapServers(),
                "group.id", "dlt-test-" + UUID.randomUUID(),
                "auto.offset.reset", "earliest"), new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(TOPIC + ".notification.DLT"));
            long end = System.nanoTime() + maxWait.toNanos();
            List<ConsumerRecord<String, String>> found = new ArrayList<>();
            while (found.isEmpty() && System.nanoTime() < end) {
                consumer.poll(Duration.ofMillis(500)).forEach(record -> {
                    if (number.equals(record.key())) {
                        found.add(record);
                    }
                });
            }
            return found;
        }
    }

    private static FeignException answer(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/", Map.of(), null, null, null);
        return FeignException.errorStatus("call",
                Response.builder().status(status).request(request).headers(Map.of()).build());
    }

    private static GreenMail startMailServer() {
        GreenMail server = new GreenMail(new ServerSetup(MAIL_PORT, null, ServerSetup.PROTOCOL_SMTP));
        server.start();
        return server;
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
