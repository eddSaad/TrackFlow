package com.TrackFlow.payment.configurations;

import com.TrackFlow.payment.exceptions.InvalidEventException;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.RecoverableDataAccessException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.FixedBackOff;

import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLRecoverableException;
import java.sql.SQLTransientException;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Slf4j
@Configuration
public class KafkaErrorConfig {

    // The JDBC types too: a connection lost during the commit is not translated to a Spring exception
    private static final List<Class<? extends Exception>> DATABASE_UNAVAILABLE = List.of(
            CannotCreateTransactionException.class,
            DataAccessResourceFailureException.class,
            RecoverableDataAccessException.class,
            TransientDataAccessException.class,
            SQLNonTransientConnectionException.class,
            SQLRecoverableException.class,
            SQLTransientException.class);

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaOperations<Object, Object> template) {
        // Always partition 0: a dead-letter topic has only one, but its source topic can have more
        DeadLetterPublishingRecoverer deadLetters = new DeadLetterPublishingRecoverer(template,
                (record, ex) -> new TopicPartition(record.topic() + KafkaTopicConfig.DLT_SUFFIX, 0));

        DefaultErrorHandler handler = new DefaultErrorHandler((record, ex) -> {
            log.error("Cash event sent to the dead-letter topic: {}, {}", record.key(), reasonOf(ex));
            deadLetters.accept(record, ex);
        }, new FixedBackOff(1000L, 3L));
        handler.setBackOffFunction((record, ex) -> {
            BackOff backOff = backOffFor(ex);
            if (backOff != null) {
                log.warn("Database unavailable, cash event waits: {}, {}", record.key(), reasonOf(ex));
            }
            return backOff;
        });
        handler.addNotRetryableExceptions(InvalidEventException.class);
        return handler;
    }

    /** Waits for the database as long as needed. Null for the other errors: they keep the default tries. */
    static BackOff backOffFor(Exception ex) {
        boolean unavailable = Stream.<Throwable>iterate(ex, Objects::nonNull, Throwable::getCause)
                .anyMatch(cause -> DATABASE_UNAVAILABLE.stream().anyMatch(type -> type.isInstance(cause)));
        return unavailable ? new FixedBackOff(5000L, FixedBackOff.UNLIMITED_ATTEMPTS) : null;
    }

    // Only the type of the other exceptions, because their messages can contain values of the event
    private static String reasonOf(Exception ex) {
        Throwable cause = ex.getCause() == null ? ex : ex.getCause();
        return cause instanceof InvalidEventException ? cause.getMessage() : cause.getClass().getSimpleName();
    }
}
