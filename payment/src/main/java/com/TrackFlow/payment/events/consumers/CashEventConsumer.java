package com.TrackFlow.payment.events.consumers;

import com.TrackFlow.payment.configurations.KafkaTopicConfig;
import com.TrackFlow.payment.events.CashEventReader;
import com.TrackFlow.payment.services.CashRecorder;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CashEventConsumer {

    private final CashEventReader cashEventReader;
    private final CashRecorder cashRecorder;

    @KafkaListener(topics = KafkaTopicConfig.SHIPMENT_CASH)
    public void onShipmentCash(String json) {
        cashRecorder.record(cashEventReader.read(json));
    }
}
