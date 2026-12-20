package com.myexpenses.monolith.bootstrap.e2e;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** E2E con PostgreSQL real (Testcontainers) y datos demo de diciembre 2026, sin mocks. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Testcontainers(disabledWithoutDocker = true)
class DashboardApiE2ETest {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer(PostgresTestImage.IMAGE);

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbc;

	@AfterEach
	void removeNonDemoTransactions() {
		jdbc.update("DELETE FROM transactions WHERE CAST(id AS text) NOT LIKE '0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e%'");
	}

	private ResultActions getJson(String url) throws Exception {
		return mockMvc.perform(get(url));
	}

	private ResultActions postJson(String body) throws Exception {
		return mockMvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content(body));
	}

	@Test
	void listsEightCategoriesIncomeFirstWithType() throws Exception {
		getJson("/api/v1/categories").andExpect(status().isOk())
				.andExpect(jsonPath("$.items", hasSize(8)))
				.andExpect(jsonPath("$.items[0].code").value("SALARY"))
				.andExpect(jsonPath("$.items[0].type").value("INCOME"))
				.andExpect(jsonPath("$.items[7].type").value("EXPENSE"));
		getJson("/api/v1/categories?yearMonth=2026-12").andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].code").value("SALARY"))
				.andExpect(jsonPath("$.items[0].transactionCount").value(1))
				.andExpect(jsonPath("$.items[0].total").value(2650.00))
				.andExpect(jsonPath("$.items[0].currency").value("EUR"))
				.andExpect(jsonPath("$.items[3].code").value("HOUSING"))
				.andExpect(jsonPath("$.items[3].transactionCount").value(1))
				.andExpect(jsonPath("$.items[3].total").value(850.00))
				.andExpect(jsonPath("$.items[3].currency").value("EUR"))
				.andExpect(jsonPath("$.items[4].code").value("GROCERIES"))
				.andExpect(jsonPath("$.items[4].transactionCount").value(2))
				.andExpect(jsonPath("$.items[4].total").value(342.30))
				.andExpect(jsonPath("$.items[5].code").value("LEISURE"))
				.andExpect(jsonPath("$.items[5].total").value(230.00));
		getJson("/api/v1/categories?type=EXPENSE").andExpect(status().isOk())
				.andExpect(jsonPath("$.items", hasSize(5)))
				.andExpect(jsonPath("$.items[*].type").value(org.hamcrest.Matchers.everyItem(
						org.hamcrest.Matchers.is("EXPENSE"))));
	}

	@Test
	void summaryOfDemoMonth() throws Exception {
		getJson("/api/v1/transactions/summary?yearMonth=2026-12").andExpect(status().isOk())
				.andExpect(jsonPath("$.currency").value("EUR"))
				.andExpect(jsonPath("$.period.from").value("2026-12-01"))
				.andExpect(jsonPath("$.period.to").value("2026-12-31"))
				.andExpect(jsonPath("$.totalIncome").value(3420.00))
				.andExpect(jsonPath("$.totalExpense").value(1645.80))
				.andExpect(jsonPath("$.balance").value(1774.20));
	}

	@Test
	void breakdownByCategoryIncomeFirstAndPercentagesSumTo100() throws Exception {
		String json = getJson("/api/v1/transactions/by-category?yearMonth=2026-12").andExpect(status().isOk())
				.andExpect(jsonPath("$.groups", hasSize(2)))
				.andExpect(jsonPath("$.groups[0].type").value("INCOME"))
				.andExpect(jsonPath("$.groups[0].total").value(3420.00))
				.andExpect(jsonPath("$.groups[0].categories[0].code").value("SALARY"))
				.andExpect(jsonPath("$.groups[0].categories[0].amount").value(2650.00))
				.andExpect(jsonPath("$.groups[0].categories[0].percentage").value(77.5))
				.andExpect(jsonPath("$.groups[0].categories[1].code").value("FREELANCE"))
				.andExpect(jsonPath("$.groups[0].categories[1].amount").value(620.00))
				.andExpect(jsonPath("$.groups[0].categories[1].percentage").value(18.1))
				.andExpect(jsonPath("$.groups[0].categories[2].code").value("INVESTMENTS"))
				.andExpect(jsonPath("$.groups[0].categories[2].amount").value(150.00))
				.andExpect(jsonPath("$.groups[0].categories[2].percentage").value(4.4))
				.andExpect(jsonPath("$.groups[1].type").value("EXPENSE"))
				.andExpect(jsonPath("$.groups[1].total").value(1645.80))
				.andExpect(jsonPath("$.groups[1].categories[0].code").value("HOUSING"))
				.andExpect(jsonPath("$.groups[1].categories[0].amount").value(850.00))
				.andExpect(jsonPath("$.groups[1].categories[0].percentage").value(51.6))
				.andExpect(jsonPath("$.groups[1].categories[1].code").value("GROCERIES"))
				.andExpect(jsonPath("$.groups[1].categories[1].amount").value(342.30))
				.andExpect(jsonPath("$.groups[1].categories[1].percentage").value(20.8))
				.andExpect(jsonPath("$.groups[1].categories[2].code").value("LEISURE"))
				.andExpect(jsonPath("$.groups[1].categories[2].amount").value(230.00))
				.andExpect(jsonPath("$.groups[1].categories[3].code").value("UTILITIES"))
				.andExpect(jsonPath("$.groups[1].categories[4].code").value("TRANSPORT"))
				.andReturn().getResponse().getContentAsString();
		for (int group = 0; group < 2; group++) {
			java.util.List<Number> pcts = com.jayway.jsonpath.JsonPath.read(json,
					"$.groups[" + group + "].categories[*].percentage");
			BigDecimal sum = pcts.stream().map(n -> new BigDecimal(n.toString())).reduce(BigDecimal.ZERO,
					BigDecimal::add);
			org.assertj.core.api.Assertions.assertThat(sum).isEqualByComparingTo("100.0");
		}
	}

	@Test
	void breakdownRestrictedByType() throws Exception {
		getJson("/api/v1/transactions/by-category?yearMonth=2026-12&type=INCOME").andExpect(status().isOk())
				.andExpect(jsonPath("$.groups", hasSize(1)))
				.andExpect(jsonPath("$.groups[0].type").value("INCOME"));
	}

	@Test
	void transactionsArePaginatedDateDesc() throws Exception {
		getJson("/api/v1/transactions?yearMonth=2026-12&size=2").andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(9))
				.andExpect(jsonPath("$.totalPages").value(5))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(2))
				.andExpect(jsonPath("$.items", hasSize(2)))
				.andExpect(jsonPath("$.items[0].date").value("2026-12-11"))
				.andExpect(jsonPath("$.items[1].date").value("2026-12-10"));
		getJson("/api/v1/transactions?yearMonth=2026-12&size=2&page=4").andExpect(status().isOk())
				.andExpect(jsonPath("$.items", hasSize(1)))
				.andExpect(jsonPath("$.items[0].date").value("2026-12-01"));
	}

	@Test
	void transactionsFilteredByType() throws Exception {
		getJson("/api/v1/transactions?yearMonth=2026-12&type=INCOME").andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.items[*].type").value(org.hamcrest.Matchers.everyItem(
						org.hamcrest.Matchers.is("INCOME"))));
	}

	@Test
	void transactionsFilteredByDateRange() throws Exception {
		getJson("/api/v1/transactions?from=2026-12-01&to=2026-12-15").andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(9));
		getJson("/api/v1/transactions?from=2026-12-10&to=2026-12-15").andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2));
	}

	@Test
	void pageOutOfRangeReturnsEmptyItems() throws Exception {
		getJson("/api/v1/transactions?yearMonth=2026-12&size=2&page=10").andExpect(status().isOk())
				.andExpect(jsonPath("$.items", hasSize(0)))
				.andExpect(jsonPath("$.totalElements").value(9));
	}

	@Test
	void invalidPeriodsReturn400() throws Exception {
		for (String url : new String[] {
				"/api/v1/transactions?yearMonth=2026-12&from=2026-12-01&to=2026-12-05",
				"/api/v1/transactions?from=2026-12-01",
				"/api/v1/transactions?from=2026-01-01&to=2027-12-31",
				"/api/v1/transactions/summary?from=2026-12-01",
				"/api/v1/transactions/by-category?from=2026-01-01&to=2027-12-31"}) {
			getJson(url).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_PERIOD"));
		}
	}

	@Test
	void postWithDateCreatesAndIsListed() throws Exception {
		postJson("""
				{"type":"EXPENSE","amount":12.50,"categoryCode":"LEISURE","description":"Cine","date":"2026-12-12"}
				""").andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/transactions/")))
				.andExpect(jsonPath("$.date").value("2026-12-12"))
				.andExpect(jsonPath("$.category.code").value("LEISURE"));
		getJson("/api/v1/transactions?yearMonth=2026-12&size=1").andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(10))
				.andExpect(jsonPath("$.items[0].description").value("Cine"));
	}

	@Test
	void postWithoutDateUsesTodayOfRealClock() throws Exception {
		String today = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Madrid")).toString();
		postJson("""
				{"type":"INCOME","amount":10.00,"categoryCode":"FREELANCE","description":"Sin fecha"}
				""").andExpect(status().isCreated())
				.andExpect(jsonPath("$.date").value(today));
	}

	@Test
	void postWithUnknownCategoryReturns404() throws Exception {
		postJson("""
				{"type":"EXPENSE","amount":10,"categoryCode":"NOPE","description":"x"}
				""").andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
	}

	@Test
	void postWithCategoryOfOtherTypeReturns404() throws Exception {
		postJson("""
				{"type":"EXPENSE","amount":10,"categoryCode":"SALARY","description":"x"}
				""").andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
	}

	@Test
	void postWithInvalidAmountOrDescriptionReturns400() throws Exception {
		postJson("""
				{"type":"EXPENSE","amount":0,"categoryCode":"LEISURE","description":"x"}
				""").andExpect(status().isBadRequest());
		postJson("""
				{"type":"EXPENSE","amount":-5,"categoryCode":"LEISURE","description":"x"}
				""").andExpect(status().isBadRequest());
		postJson("""
				{"type":"EXPENSE","amount":5,"categoryCode":"LEISURE","description":""}
				""").andExpect(status().isBadRequest());
		postJson("{\"type\":\"EXPENSE\",\"amount\":5,\"categoryCode\":\"LEISURE\",\"description\":\"" + "a".repeat(61)
				+ "\"}").andExpect(status().isBadRequest());
	}
}
