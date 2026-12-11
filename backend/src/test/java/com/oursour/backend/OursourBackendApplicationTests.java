package com.oursour.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@org.springframework.test.context.ActiveProfiles("demo")
@org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named="EP3_DB_TEST", matches="true")
class OursourBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
