package com.TrackFlow.notification.configuration;

import com.TrackFlow.notification.exceptions.AddressRefusedException;
import com.TrackFlow.notification.exceptions.InvalidEventException;
import com.TrackFlow.notification.exceptions.InvalidRecipientException;
import com.TrackFlow.notification.exceptions.MailServerUnavailableException;
import com.TrackFlow.notification.exceptions.ShipmentNotFoundException;
import com.TrackFlow.notification.exceptions.ShipmentServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer.HeaderNames.HeadersToAdd;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.FixedBackOff;

import java.time.Duration;

@Slf4j
@Configuration
public class KafkaErrorConfig {

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaOperations<Object, Object> template,
                                          ShipmentEmailProperties properties) {
        DeadLetterPublishingRecoverer deadLetters = deadLetters(template);
        DefaultErrorHandler handler = new DefaultErrorHandler((record, ex) -> {
            log.error("Event sent to the dead-letter topic: {}, {}", record.key(), reasonOf(ex));
            deadLetters.accept(record, ex);
        }, new FixedBackOff(1000L, 3L));
        handler.setBackOffFunction((record, ex) -> {
            log.warn("Email of the shipment {} will be tried again: {}", record.key(), reasonOf(ex));
            return backOffFor(ex, properties.retryInterval());
        });
        handler.addNotRetryableExceptions(InvalidEventException.class, ShipmentNotFoundException.class,
                AddressRefusedException.class, InvalidRecipientException.class);
        // Spring would log the exceptions with their messages, which can contain an email address or a name
        handler.setLogLevel(KafkaException.Level.DEBUG);
        return handler;
    }

    /**
     * Without limit when another server is unavailable: the consumer itself ignores the events that become too old.
     * Null for the other errors: they keep the default tries.
     */
    static BackOff backOffFor(Exception ex, Duration retryInterval) {
        Throwable cause = causeOf(ex);
        boolean unavailable = cause instanceof ShipmentServiceUnavailableException
                || cause instanceof MailServerUnavailableException;
        return unavailable ? new FixedBackOff(retryInterval.toMillis(), FixedBackOff.UNLIMITED_ATTEMPTS) : null;
    }

    private static DeadLetterPublishingRecoverer deadLetters(KafkaOperations<Object, Object> template) {
        // Always partition 0: a dead-letter topic has only one, but its source topic can have more
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
                (record, ex) -> new TopicPartition(KafkaTopicConfig.DEAD_LETTERS, 0));
        // No personal data in Kafka
        recoverer.excludeHeader(HeadersToAdd.EX_MSG, HeadersToAdd.EX_STACKTRACE);
        return recoverer;
    }

    // Only the type, for the same reason as the log level
    private static String reasonOf(Exception ex) {
        return causeOf(ex).getClass().getSimpleName();
    }

    /** Spring wraps the exceptions of a listener. */
    private static Throwable causeOf(Exception ex) {
        return ex.getCause() == null ? ex : ex.getCause();
    }
}
