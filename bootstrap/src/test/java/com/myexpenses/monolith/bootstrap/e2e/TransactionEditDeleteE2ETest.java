package com.myexpenses.monolith.bootstrap.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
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

/** E2E de la pantalla "Editar y eliminar movimiento" con PostgreSQL real y datos demo. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Testcontainers(disabledWithoutDocker = true)
class TransactionEditDeleteE2ETest {

	private static final String UNKNOWN = "/api/v1/transactions/ffffffff-ffff-ffff-ffff-ffffffffffff";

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

	private static String body(String type, String amount, String category, String description, String date) {
		return "{\"type\":\"%s\",\"amount\":%s,\"categoryCode\":\"%s\",\"description\":\"%s\",\"date\":\"%s\"}"
				.formatted(type, amount, category, description, date);
	}

	private String createLeisureExpense() throws Exception {
		return mockMvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON)
						.content(body("EXPENSE", "10.00", "LEISURE", "Cine", "2026-12-12")))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getHeader("Location");
	}

	private ResultActions update(String url, String json) throws Exception {
		return mockMvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private void expectTotals(String month, double income, double expense) throws Exception {
		mockMvc.perform(get("/api/v1/transactions/summary?yearMonth=" + month)).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalIncome").value(income))
				.andExpect(jsonPath("$.totalExpense").value(expense));
	}

	private void expectCategoryAmount(String month, String type, String category, double amount) throws Exception {
		mockMvc.perform(get("/api/v1/transactions/by-category?yearMonth=" + month + "&type=" + type))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.groups[0].categories[?(@.code=='" + category + "')].amount").value(amount));
	}

	@Test
	void createReadEditAndDeleteKeepTotalsAndBreakdownCoherent() throws Exception {
		expectTotals("2026-12", 3420.00, 1645.80);
		String url = createLeisureExpense();
		String created = mockMvc.perform(get(url)).andExpect(status().isOk())
				.andExpect(jsonPath("$.description").value("Cine"))
				.andExpect(jsonPath("$.category.code").value("LEISURE"))
				.andReturn().getResponse().getContentAsString();
		String createdAt = JsonPath.read(created, "$.createdAt");
		expectTotals("2026-12", 3420.00, 1655.80);

		// importe y categoria
		update(url, body("EXPENSE", "30.00", "GROCERIES", "Mercado", "2026-12-12")).andExpect(status().isOk())
				.andExpect(jsonPath("$.category.code").value("GROCERIES"))
				.andExpect(jsonPath("$.signedAmount").value(-30.00));
		expectTotals("2026-12", 3420.00, 1675.80);
		expectCategoryAmount("2026-12", "EXPENSE", "GROCERIES", 372.30);
		expectCategoryAmount("2026-12", "EXPENSE", "LEISURE", 230.00);

		// tipo
		update(url, body("INCOME", "30.00", "SALARY", "Devolucion", "2026-12-12")).andExpect(status().isOk())
				.andExpect(jsonPath("$.signedAmount").value(30.00));
		expectTotals("2026-12", 3450.00, 1645.80);
		expectCategoryAmount("2026-12", "INCOME", "SALARY", 2680.00);
		expectCategoryAmount("2026-12", "EXPENSE", "GROCERIES", 342.30);

		// cambio de mes: cambian ambos
		update(url, body("INCOME", "30.00", "SALARY", "Devolucion", "2026-11-15")).andExpect(status().isOk());
		expectTotals("2026-12", 3420.00, 1645.80);
		expectTotals("2026-11", 30.00, 0);

		mockMvc.perform(get(url)).andExpect(status().isOk())
				.andExpect(jsonPath("$.date").value("2026-11-15"))
				.andExpect(jsonPath("$.description").value("Devolucion"))
				.andExpect(jsonPath("$.createdAt").value(createdAt));

		mockMvc.perform(delete(url)).andExpect(status().isNoContent());
		expectTotals("2026-11", 0, 0);
		expectTotals("2026-12", 3420.00, 1645.80);
		mockMvc.perform(get(url)).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("TRANSACTION_NOT_FOUND"));
		mockMvc.perform(delete(url)).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("TRANSACTION_NOT_FOUND"));
		update(url, body("EXPENSE", "1.00", "LEISURE", "x", "2026-12-12")).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("TRANSACTION_NOT_FOUND"));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM transactions", Integer.class)).isEqualTo(9);
	}

	@Test
	void unknownIdIs404AndUpdateNeverInserts() throws Exception {
		mockMvc.perform(get(UNKNOWN)).andExpect(status().isNotFound());
		mockMvc.perform(delete(UNKNOWN)).andExpect(status().isNotFound());
		update(UNKNOWN, body("EXPENSE", "1.00", "LEISURE", "x", "2026-12-12")).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("TRANSACTION_NOT_FOUND"));
		mockMvc.perform(get("/api/v1/transactions?yearMonth=2026-12")).andExpect(status().isOk())
				.andExpect(jsonPath("$.items", hasSize(9)));
	}

	@Test
	void categoryOfOtherTypeIs404AndLeavesTheTransactionUntouched() throws Exception {
		String url = createLeisureExpense();
		update(url, body("EXPENSE", "99.00", "SALARY", "otro", "2026-12-12")).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
		mockMvc.perform(get(url)).andExpect(status().isOk())
				.andExpect(jsonPath("$.amount").value(10.00))
				.andExpect(jsonPath("$.description").value("Cine"));
	}

	@Test
	void storedDateOutOfRangeIsReadableAndDeletableButCannotBeSavedAgain() throws Exception {
		String url = createLeisureExpense();
		jdbc.update("UPDATE transactions SET transaction_date = DATE '1899-12-31' WHERE CAST(id AS text) = ?",
				url.substring(url.lastIndexOf('/') + 1));

		mockMvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.date").value("1899-12-31"));
		update(url, body("EXPENSE", "10.00", "LEISURE", "Cine", "1899-12-31")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_DATE"));
		mockMvc.perform(delete(url)).andExpect(status().isNoContent());
	}
}
