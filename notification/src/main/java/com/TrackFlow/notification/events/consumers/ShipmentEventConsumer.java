package com.TrackFlow.notification.events.consumers;

import com.TrackFlow.notification.configuration.KafkaTopicConfig;
import com.TrackFlow.notification.events.ShipmentEventReader;
import com.TrackFlow.notification.services.ShipmentEmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ShipmentEventConsumer {

    private final ShipmentEventReader eventReader;
    private final ShipmentEmailService shipmentEmailService;

    @KafkaListener(topics = KafkaTopicConfig.SHIPMENT_STATUS_CHANGED)
    public void onStatusChanged(String json) {
        shipmentEmailService.notify(eventReader.read(json));
    }
}
