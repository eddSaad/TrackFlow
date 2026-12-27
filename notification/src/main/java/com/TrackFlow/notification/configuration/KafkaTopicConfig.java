package com.TrackFlow.notification.configuration;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    public static final String SHIPMENT_STATUS_CHANGED = "shipment.status-changed";
    /** With the name of the service, because tracking already uses shipment.status-changed.DLT. */
    static final String DEAD_LETTERS = SHIPMENT_STATUS_CHANGED + ".notification.DLT";

    @Bean
    NewTopic shipmentStatusChangedDeadLetters() {
        return TopicBuilder.name(DEAD_LETTERS).partitions(1).replicas(1).build();
    }
}
