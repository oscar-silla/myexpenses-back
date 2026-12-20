package com.myexpenses.monolith.bootstrap.e2e;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * "Hoy" determinista: 2026-12-31T23:30Z es 2027-01-01 00:30 en Europe/Madrid (UTC+1), por lo que
 * la fecha por defecto debe ser 2027-01-01 (no el 2026-12-31 que daria UTC).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Import(FixedClockE2ETest.FixedClockConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class FixedClockE2ETest {

	@TestConfiguration
	static class FixedClockConfig {
		@Bean
		@Primary
		Clock fixedClock() {
			return Clock.fixed(Instant.parse("2026-12-31T23:30:00Z"), ZoneId.of("Europe/Madrid"));
		}
	}

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer(PostgresTestImage.IMAGE);

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbc;

	@AfterEach
	void cleanUp() {
		jdbc.update("DELETE FROM transactions WHERE CAST(id AS text) NOT LIKE '0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e%'");
	}

	@Test
	void postWithoutDateUsesBusinessClockZone() throws Exception {
		mockMvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content("""
				{"type":"EXPENSE","amount":9.99,"categoryCode":"LEISURE","description":"Medianoche"}
				""")).andExpect(status().isCreated()).andExpect(jsonPath("$.date").value("2027-01-01"));
		mockMvc.perform(get("/api/v1/transactions?yearMonth=2027-01")).andExpect(status().isOk())
				.andExpect(jsonPath("$.items", hasSize(1)))
				.andExpect(jsonPath("$.items[0].description").value("Medianoche"));
	}

	@Test
	void defaultPeriodIsCurrentMonthOfBusinessClock() throws Exception {
		mockMvc.perform(get("/api/v1/transactions/summary")).andExpect(status().isOk())
				.andExpect(jsonPath("$.period.from").value("2027-01-01"))
				.andExpect(jsonPath("$.period.to").value("2027-01-31"));
	}

	@Test
	void categoryListingDefaultsToCurrentMonthOfBusinessClock() throws Exception {
		mockMvc.perform(get("/api/v1/categories")).andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].code").value("SALARY"))
				.andExpect(jsonPath("$.items[0].transactionCount").value(0))
				.andExpect(jsonPath("$.items[0].total").value(0));
		mockMvc.perform(get("/api/v1/categories?yearMonth=2026-12")).andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].transactionCount").value(1));
	}
}
