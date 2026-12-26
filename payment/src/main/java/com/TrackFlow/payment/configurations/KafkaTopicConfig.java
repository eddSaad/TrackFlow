package com.TrackFlow.payment.configurations;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    public static final String SHIPMENT_CASH = "shipment.cash";
    static final String DLT_SUFFIX = ".DLT";

    @Bean
    NewTopic shipmentCashDlt() {
        return TopicBuilder.name(SHIPMENT_CASH + DLT_SUFFIX).partitions(1).replicas(1).build();
    }
}
