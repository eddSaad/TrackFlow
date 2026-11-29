package com.TrackFlow.tracking.configuration;

import com.mongodb.DuplicateKeyException;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataAccessException;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Slf4j
@Configuration
public class KafkaErrorConfig {
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaOperations<Object, Object> template){
        DeadLetterPublishingRecoverer dlt = new DeadLetterPublishingRecoverer(template);

        ConsumerRecordRecoverer recoverer = (ConsumerRecord<?, ?> record, Exception ex) -> {
            if (ex.getCause() instanceof DuplicateKeyException) {
                log.info("Duplicate event ignored: {}", record.key());
                return;
            }else if(ex.getCause() instanceof DataAccessException){
                log.error("Mongo failure, sending to DLT: {}", record.key());
            }
            dlt.accept(record, ex);
        };
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
        handler.addNotRetryableExceptions(DuplicateKeyException.class);
        return handler;
    }

}
