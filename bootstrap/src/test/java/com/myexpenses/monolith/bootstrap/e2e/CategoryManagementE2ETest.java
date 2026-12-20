package com.myexpenses.monolith.bootstrap.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.net.URI;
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

/** E2E de la gestion de categorias con PostgreSQL real (Testcontainers) y perfil demo. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Testcontainers(disabledWithoutDocker = true)
class CategoryManagementE2ETest {

	private static final String UNKNOWN_CODE = "ffffffffffffffffffffffffffffffff";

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
		jdbc.update("DELETE FROM categories WHERE code ~ '^[0-9a-f]{32}$'");
	}

	private ResultActions createCategory(String name, String type) throws Exception {
		return mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"" + name + "\",\"type\":\"" + type + "\",\"color\":\"#112233\"}"));
	}

	private String codeOf(ResultActions created) throws Exception {
		return JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.code");
	}

	@Test
	void fullCategoryLifecycle() throws Exception {
		// crear "Salud": code de 32 hex y Location
		ResultActions created = createCategory("Salud", "EXPENSE").andExpect(status().isCreated())
				.andExpect(jsonPath("$.code").value(org.hamcrest.Matchers.matchesPattern("[0-9a-f]{32}")))
				.andExpect(jsonPath("$.name").value("Salud"))
				.andExpect(jsonPath("$.type").value("EXPENSE"));
		String code = codeOf(created);
		assertThat(created.andReturn().getResponse().getHeader("Location"))
				.endsWith("/api/v1/categories/EXPENSE/" + code);

		// duplicado por nombre normalizado
		createCategory("salud", "EXPENSE").andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CATEGORY_ALREADY_EXISTS"));

		// la enie se conserva: "Año" y "Ano" son distintas
		createCategory("Año", "EXPENSE").andExpect(status().isCreated());
		createCategory("Ano", "EXPENSE").andExpect(status().isCreated());

		// renombrar y reutilizar el nombre
		mockMvc.perform(patch("/api/v1/categories/EXPENSE/" + code).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Gastos Médicos\"}")).andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Gastos Médicos"))
				.andExpect(jsonPath("$.code").value(code));
		createCategory("Salud", "EXPENSE").andExpect(status().isCreated());

		// listado con transactionCount 0
		mockMvc.perform(get("/api/v1/categories?yearMonth=2026-12")).andExpect(status().isOk())
				.andExpect(jsonPath("$.items[?(@.code=='" + code + "')].transactionCount").value(0))
				.andExpect(jsonPath("$.items[?(@.code=='" + code + "')].name").value("Gastos Médicos"));

		// transaccion en la categoria
		mockMvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content(
				"{\"type\":\"EXPENSE\",\"amount\":30.00,\"categoryCode\":\"" + code
						+ "\",\"description\":\"Dentista\",\"date\":\"2026-12-12\"}"))
				.andExpect(status().isCreated());
		mockMvc.perform(get("/api/v1/categories?yearMonth=2026-12")).andExpect(status().isOk())
				.andExpect(jsonPath("$.items[?(@.code=='" + code + "')].transactionCount").value(1))
				.andExpect(jsonPath("$.items[?(@.code=='" + code + "')].total").value(30.00));

		// borrado con transacciones y sin flag
		mockMvc.perform(delete("/api/v1/categories/EXPENSE/" + code)).andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CATEGORY_IN_USE"));
		assertThat(countTransactionsOf(code)).isEqualTo(1);

		// borrado conjunto
		mockMvc.perform(delete("/api/v1/categories/EXPENSE/" + code + "?deleteTransactions=true"))
				.andExpect(status().isNoContent());
		assertThat(countTransactionsOf(code)).isZero();
		mockMvc.perform(get("/api/v1/transactions?yearMonth=2026-12")).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(9));
		mockMvc.perform(get("/api/v1/categories")).andExpect(status().isOk())
				.andExpect(jsonPath("$.items[?(@.code=='" + code + "')]", hasSize(0)));

		// ya no existe
		mockMvc.perform(delete("/api/v1/categories/EXPENSE/" + code)).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
	}

	@Test
	void categoryWithoutTransactionsIsDeletedWithoutFlag() throws Exception {
		String code = codeOf(createCategory("Temporal", "INCOME").andExpect(status().isCreated()));
		mockMvc.perform(delete("/api/v1/categories/INCOME/" + code)).andExpect(status().isNoContent());
	}

	@Test
	void unknownCategoryIs404EverywhereAndNoUnprocessable() throws Exception {
		mockMvc.perform(patch("/api/v1/categories/EXPENSE/" + UNKNOWN_CODE).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"X\"}")).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
		mockMvc.perform(delete("/api/v1/categories/EXPENSE/" + UNKNOWN_CODE)).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
		mockMvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content(
				"{\"type\":\"EXPENSE\",\"amount\":5,\"categoryCode\":\"" + UNKNOWN_CODE + "\",\"description\":\"x\"}"))
				.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
	}

	@Test
	void emptyPatchReturns400() throws Exception {
		String code = codeOf(createCategory("ParaPatch", "EXPENSE").andExpect(status().isCreated()));
		mockMvc.perform(patch("/api/v1/categories/EXPENSE/" + code).contentType(MediaType.APPLICATION_JSON)
				.content("{}")).andExpect(status().isBadRequest());
	}

	@Test
	void blankCodeReturns400() throws Exception {
		mockMvc.perform(patch(URI.create("/api/v1/categories/EXPENSE/%20")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"X\"}")).andExpect(status().isBadRequest());
		mockMvc.perform(delete(URI.create("/api/v1/categories/EXPENSE/%20"))).andExpect(status().isBadRequest());
	}

	private Integer countTransactionsOf(String code) {
		return jdbc.queryForObject("SELECT count(*) FROM transactions WHERE category_code = ?", Integer.class, code);
	}
}
