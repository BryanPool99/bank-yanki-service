package com.bank.yanki;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Verifies that the Yanki application context starts successfully.
 */
@SpringBootTest(properties = {
		"spring.cloud.config.enabled=false",
		"eureka.client.enabled=false",
		"spring.data.mongodb.auto-index-creation=false",
		"spring.kafka.listener.auto-startup=false"
})
class YankiServiceApplicationTests {

	@Test
	void contextLoads() {
	}
}
