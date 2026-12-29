package com.TrackFlow.tracking;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** Starts without MongoDB and without Kafka. */
@SpringBootTest(properties = {"spring.data.mongodb.auto-index-creation=false", "spring.kafka.listener.auto-startup=false"})
class TrackingApplicationTests {

	@Test
	void contextLoads() {
	}

}
