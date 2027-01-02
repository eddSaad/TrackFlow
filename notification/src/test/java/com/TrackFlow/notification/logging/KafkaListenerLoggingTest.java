package com.TrackFlow.notification.logging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.annotation.KafkaListener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@ExtendWith(OutputCaptureExtension.class)
class KafkaListenerLoggingTest {

    @Test
    void logsTheFailureOfAListenerWithoutTheEvent(CapturedOutput output) {
        AspectJProxyFactory factory = new AspectJProxyFactory(new SampleConsumer());
        factory.setProxyTargetClass(true);
        factory.addAspect(new MethodLoggingAspect());
        SampleConsumer consumer = factory.getProxy();

        assertThat(catchThrowable(() -> consumer.onEvent("SECRET-123"))).hasMessage("SECRET-123");

        assertThat(output).containsPattern("KAFKA SampleConsumer\\.onEvent IllegalStateException in \\d+ ms")
                .doesNotContain("SECRET-123");
    }

    static class SampleConsumer {

        @KafkaListener(topics = "sample")
        public void onEvent(String json) {
            throw new IllegalStateException(json);
        }
    }
}
