package com.user_service.user_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
class UserServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
