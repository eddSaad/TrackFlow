package com.TrackFlow.payment.configurations;

import com.TrackFlow.payment.exceptions.InvalidEventException;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Slf4j
@Configuration
public class KafkaErrorConfig {

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaOperations<Object, Object> template) {
        // Always partition 0: a dead-letter topic has only one, but its source topic can have more
        DeadLetterPublishingRecoverer deadLetters = new DeadLetterPublishingRecoverer(template,
                (record, ex) -> new TopicPartition(record.topic() + KafkaTopicConfig.DLT_SUFFIX, 0));

        DefaultErrorHandler handler = new DefaultErrorHandler((record, ex) -> {
            log.error("Cash event sent to the dead-letter topic: {}, {}", record.key(), reasonOf(ex));
            deadLetters.accept(record, ex);
        }, new FixedBackOff(1000L, 3L));
        handler.addNotRetryableExceptions(InvalidEventException.class);
        return handler;
    }

    // Only the type of the other exceptions, because their messages can contain values of the event
    private static String reasonOf(Exception ex) {
        Throwable cause = ex.getCause() == null ? ex : ex.getCause();
        return cause instanceof InvalidEventException ? cause.getMessage() : cause.getClass().getSimpleName();
    }
}
