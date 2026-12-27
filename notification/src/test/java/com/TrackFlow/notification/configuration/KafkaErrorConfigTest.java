package com.TrackFlow.notification.configuration;

import com.TrackFlow.notification.exceptions.InvalidEventException;
import com.TrackFlow.notification.exceptions.MailServerUnavailableException;
import com.TrackFlow.notification.exceptions.NotificationDeliveryException;
import com.TrackFlow.notification.exceptions.ShipmentServiceUnavailableException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.kafka.listener.ListenerExecutionFailedException;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.BackOffExecution;

import java.time.Duration;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaErrorConfigTest {

    @ParameterizedTest
    @MethodSource
    void unavailableServer_isTriedAgainEveryTenSeconds_withoutLimit(Exception ex) {
        BackOffExecution tries = backOffFor(ex).start();

        assertThat(IntStream.range(0, 10_000).mapToLong(i -> tries.nextBackOff())).containsOnly(10_000L);
    }

    static Stream<Exception> unavailableServer_isTriedAgainEveryTenSeconds_withoutLimit() {
        return Stream.of(new ShipmentServiceUnavailableException(), new MailServerUnavailableException());
    }

    @ParameterizedTest
    @MethodSource
    void otherErrors_keepTheDefaultTries(Exception ex) {
        assertThat(backOffFor(ex)).isNull();
    }

    static Stream<Exception> otherErrors_keepTheDefaultTries() {
        return Stream.of(new InvalidEventException("missing value"), new NotificationDeliveryException("refused"),
                new IllegalStateException("bug"));
    }

    private static BackOff backOffFor(Exception ex) {
        return KafkaErrorConfig.backOffFor(
                new ListenerExecutionFailedException("listener failed", ex), Duration.ofSeconds(10));
    }
}
