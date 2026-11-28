package com.example.demo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class EurekaServerApplicationTests {

	@Autowired
	private WebApplicationContext context;

	@Value("${server.port}")
	private String serverPort;

	@Value("${spring.application.name}")
	private String appName;

	@Test
	@DisplayName("EurekaServer context loads with expected name, port, and actuator health/info")
	void contextLoadsAndActuatorHealthUp() throws Exception {
		assertThat(serverPort).isEqualTo("9000");
		assertThat(appName).isEqualTo("EUREKA-SERVER");

		MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));

		mockMvc.perform(get("/actuator/info"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.app.name").value("GridPulse Eureka Discovery Server"));
	}
}
