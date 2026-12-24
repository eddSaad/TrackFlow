package com.TrackFlow.tracking.configuration;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    static final String DLT_SUFFIX = ".DLT";

    @Bean
    NewTopic shipmentCreatedDlt() {
        return TopicBuilder.name("shipment.created" + DLT_SUFFIX).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic shipmentStatusChangedDlt() {
        return TopicBuilder.name("shipment.status-changed" + DLT_SUFFIX).partitions(1).replicas(1).build();
    }
}