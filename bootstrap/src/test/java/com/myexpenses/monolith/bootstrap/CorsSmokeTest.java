package com.myexpenses.monolith.bootstrap;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.hamcrest.Matchers.containsString;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("nodb")
class CorsSmokeTest {

	private static final String FRONT_ORIGIN = "http://localhost:4200";

	@Autowired
	private MockMvc mockMvc;

	@Test
	void frontOriginIsAllowedOnSimpleRequest() throws Exception {
		mockMvc.perform(get("/api/v1/ping").header(HttpHeaders.ORIGIN, FRONT_ORIGIN))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT_ORIGIN));
	}

	@Test
	void preflightFromFrontOriginIsAccepted() throws Exception {
		mockMvc.perform(options("/api/v1/transactions")
						.header(HttpHeaders.ORIGIN, FRONT_ORIGIN)
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT_ORIGIN));
	}

	@ParameterizedTest
	@ValueSource(strings = {"PATCH", "DELETE", "POST", "GET"})
	void preflightAllowsCategoryMethods(String method) throws Exception {
		mockMvc.perform(options("/api/v1/categories/abc")
						.header(HttpHeaders.ORIGIN, FRONT_ORIGIN)
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT_ORIGIN))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString(method)));
	}

	@ParameterizedTest
	@ValueSource(strings = {"TRACE"})
	void preflightRejectsNotAllowedMethods(String method) throws Exception {
		mockMvc.perform(options("/api/v1/categories/abc")
						.header(HttpHeaders.ORIGIN, FRONT_ORIGIN)
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method))
				.andExpect(status().isForbidden());
	}

	@ParameterizedTest
	@ValueSource(strings = {"GET", "PUT", "DELETE"})
	void preflightAllowsTransactionItemMethods(String method) throws Exception {
		mockMvc.perform(options("/api/v1/transactions/0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e29")
						.header(HttpHeaders.ORIGIN, FRONT_ORIGIN)
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT_ORIGIN))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString(method)));
	}

	@Test
	void otherOriginIsRejected() throws Exception {
		mockMvc.perform(get("/api/v1/ping").header(HttpHeaders.ORIGIN, "http://evil.example"))
				.andExpect(status().isForbidden());
	}
}
