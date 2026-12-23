package com.myexpenses.monolith.infrastructure.rest.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.yaml.snakeyaml.Yaml;

/**
 * Test de contrato sobre {@code openapi.yaml} (T1). Parsea el YAML con SnakeYAML y comprueba
 * paths, operationIds, tags, validaciones, periodo, errores y ausencia de operaciones fuera del MVP.
 */
@SuppressWarnings("unchecked")
class OpenApiContractTest {

	private static final String SPEC_RESOURCE = "/openapi/openapi.yaml";
	private static final String PROBLEM_JSON = "application/problem+json";
	private static final String JSON = "application/json";
	private static final Set<String> HTTP_METHODS =
			Set.of("get", "put", "post", "delete", "patch", "head", "options", "trace");
	private static final Set<String> PLANNED_ERROR_CODES = Set.of(
			"VALIDATION_ERROR", "INVALID_PERIOD", "INVALID_AMOUNT", "INVALID_DESCRIPTION",
			"INVALID_DATE", "CATEGORY_NOT_FOUND", "CATEGORY_ALREADY_EXISTS", "CATEGORY_IN_USE", "TRANSACTION_NOT_FOUND", "INTERNAL_ERROR");
	private static final String CATEGORY_ITEM_PATH = "/api/v1/categories/{type}/{code}";
	private static final String TRANSACTION_ITEM_PATH = "/api/v1/transactions/{id}";

	/** Operaciones esperadas (plan 4.1). */
	record Expected(String operationId, String method, String path, String tag) {
	}

	private static final List<Expected> EXPECTED = List.of(
			new Expected("ping", "get", "/api/v1/ping", "Ping"),
			new Expected("listCategories", "get", "/api/v1/categories", "Categories"),
			new Expected("createCategory", "post", "/api/v1/categories", "Categories"),
			new Expected("updateCategory", "patch", "/api/v1/categories/{type}/{code}", "Categories"),
			new Expected("deleteCategory", "delete", "/api/v1/categories/{type}/{code}", "Categories"),
			new Expected("createTransaction", "post", "/api/v1/transactions", "Transactions"),
			new Expected("listTransactions", "get", "/api/v1/transactions", "Transactions"),
			new Expected("getTransaction", "get", "/api/v1/transactions/{id}", "Transactions"),
			new Expected("updateTransaction", "put", "/api/v1/transactions/{id}", "Transactions"),
			new Expected("deleteTransaction", "delete", "/api/v1/transactions/{id}", "Transactions"),
			new Expected("getPeriodSummary", "get", "/api/v1/transactions/summary", "Statistics"),
			new Expected("getCategoryBreakdown", "get", "/api/v1/transactions/by-category", "Statistics"));

	private static final List<String> PATHS = List.of(
			"/api/v1/ping", "/api/v1/categories", "/api/v1/categories/{type}/{code}", "/api/v1/transactions",
			"/api/v1/transactions/summary", "/api/v1/transactions/by-category", "/api/v1/transactions/{id}");

	private static Map<String, Object> spec;
	private static String rawText;

	@BeforeAll
	static void loadSpec() throws IOException {
		try (InputStream in = OpenApiContractTest.class.getResourceAsStream(SPEC_RESOURCE)) {
			assertThat(in).as("%s en el classpath de test", SPEC_RESOURCE).isNotNull();
			rawText = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		spec = asMap(new Yaml().load(rawText), "raiz");
	}

	// ---------------------------------------------------------------- paths y operaciones

	@Test
	void exposesExactlyTheExpectedPaths() {
		assertThat(asMap(spec.get("paths"), "paths").keySet())
				.containsExactlyInAnyOrderElementsOf(PATHS);
	}

	@Test
	void operationIdsAreUniqueAndExactlyTheExpectedSet() {
		List<Object> ids = new ArrayList<>();
		for (String path : PATHS) {
			for (String method : methodsOf(path)) {
				ids.add(operation(path, method).get("operationId"));
			}
		}
		assertThat(ids).doesNotHaveDuplicates();
		assertThat(ids).containsExactlyInAnyOrderElementsOf(
				EXPECTED.stream().map(Expected::operationId).toList());
	}

	@Test
	void eachPathExposesOnlyTheExpectedMethods() {
		for (String path : PATHS) {
			List<String> expectedMethods = EXPECTED.stream()
					.filter(e -> e.path().equals(path))
					.map(Expected::method)
					.toList();
			assertThat(methodsOf(path)).as("metodos de %s", path)
					.containsExactlyInAnyOrderElementsOf(expectedMethods);
		}
	}

	@Test
	void updateAndDeleteExistOnlyOnItemPaths() {
		for (String path : PATHS) {
			if (!path.equals(TRANSACTION_ITEM_PATH)) {
				assertThat(methodsOf(path)).as("metodos de %s", path).doesNotContain("put");
			}
			if (!path.equals(CATEGORY_ITEM_PATH) && !path.equals(TRANSACTION_ITEM_PATH)) {
				assertThat(methodsOf(path)).as("metodos de %s", path).doesNotContain("patch", "delete");
			}
		}
		assertThat(methodsOf("/api/v1/transactions")).containsExactlyInAnyOrder("get", "post");
		assertThat(methodsOf("/api/v1/categories")).containsExactlyInAnyOrder("get", "post");
		assertThat(methodsOf(CATEGORY_ITEM_PATH)).containsExactlyInAnyOrder("delete", "patch");
		assertThat(methodsOf(TRANSACTION_ITEM_PATH)).containsExactlyInAnyOrder("get", "put", "delete");
	}

	@ParameterizedTest
	@ValueSource(strings = {"get", "put", "delete"})
	void transactionItemIdIsARequiredUuidPathParameter(String method) {
		Map<String, Object> id = param(TRANSACTION_ITEM_PATH, method, "id");
		assertThat(id.get("in")).isEqualTo("path");
		assertThat(isRequired(id)).isTrue();
		assertThat(paramSchema(TRANSACTION_ITEM_PATH, method, "id").get("type")).isEqualTo("string");
		assertThat(paramSchema(TRANSACTION_ITEM_PATH, method, "id").get("format")).isEqualTo("uuid");
		Map<String, Object> responses = asMap(operation(TRANSACTION_ITEM_PATH, method).get("responses"), "r");
		assertThat(asMap(responses.get("404"), "404").get("$ref")).isEqualTo("#/components/responses/NotFound");
	}

	@Test
	void deleteTransactionReturns204WithoutBody() {
		assertThat(response(TRANSACTION_ITEM_PATH, "delete", "204")).doesNotContainKey("content");
	}

	@Test
	void updateTransactionBodyIsRequiredAndAllFieldsAreRequiredWithSameLimitsAsCreation() {
		Map<String, Object> body = asMap(operation(TRANSACTION_ITEM_PATH, "put").get("requestBody"), "requestBody");
		assertThat(body.get("required")).isEqualTo(true);
		assertThat(contentSchemaRef(body, JSON)).isEqualTo("#/components/schemas/UpdateTransactionRequest");
		assertThat(requiredOf(schema("UpdateTransactionRequest")))
				.containsExactlyInAnyOrder("type", "amount", "categoryCode", "description", "date");
		assertThat(enumOf(property("UpdateTransactionRequest", "type"))).containsExactly("INCOME", "EXPENSE");
		assertThat(number(property("UpdateTransactionRequest", "amount").get("minimum"))).isEqualTo(0.01);
		assertThat(number(property("UpdateTransactionRequest", "amount").get("maximum"))).isEqualTo(999999999.99);
		assertThat(number(property("UpdateTransactionRequest", "categoryCode").get("minLength"))).isEqualTo(1);
		assertThat(number(property("UpdateTransactionRequest", "categoryCode").get("maxLength"))).isEqualTo(32);
		assertThat(number(property("UpdateTransactionRequest", "description").get("minLength"))).isEqualTo(1);
		assertThat(number(property("UpdateTransactionRequest", "description").get("maxLength"))).isEqualTo(60);
		assertThat(property("UpdateTransactionRequest", "date").get("format")).isEqualTo("date");
	}

	@Test
	void notFoundResponseMentionsTransactionNotFound() {
		Map<String, Object> notFound = asMap(lookup("#/components/responses/NotFound"), "NotFound");
		assertThat(String.valueOf(notFound.get("description"))).contains("TRANSACTION_NOT_FOUND");
		assertThat(String.valueOf(property("Problem", "code").get("description"))).contains("TRANSACTION_NOT_FOUND");
	}

	@Test
	void categoryItemPathParametersAreTypeEnumAndBoundedCode() {
		Map<String, Object> type = param(CATEGORY_ITEM_PATH, "patch", "type");
		assertThat(type.get("in")).isEqualTo("path");
		assertThat(isRequired(type)).isTrue();
		assertThat(enumOf(paramSchema(CATEGORY_ITEM_PATH, "patch", "type"))).containsExactly("INCOME", "EXPENSE");
		Map<String, Object> code = param(CATEGORY_ITEM_PATH, "delete", "code");
		assertThat(code.get("in")).isEqualTo("path");
		assertThat(isRequired(code)).isTrue();
		assertThat(number(paramSchema(CATEGORY_ITEM_PATH, "delete", "code").get("minLength"))).isEqualTo(1);
		assertThat(number(paramSchema(CATEGORY_ITEM_PATH, "delete", "code").get("maxLength"))).isEqualTo(32);
	}

	@Test
	void deleteTransactionsIsOptionalBooleanDefaultingToFalse() {
		Map<String, Object> param = param(CATEGORY_ITEM_PATH, "delete", "deleteTransactions");
		assertThat(param.get("in")).isEqualTo("query");
		assertThat(isRequired(param)).isFalse();
		Map<String, Object> schema = paramSchema(CATEGORY_ITEM_PATH, "delete", "deleteTransactions");
		assertThat(schema.get("type")).isEqualTo("boolean");
		assertThat(schema.get("default")).isEqualTo(false);
	}

	@Test
	void deleteCategoryReturns204WithoutBody() {
		Map<String, Object> response = response(CATEGORY_ITEM_PATH, "delete", "204");
		assertThat(response).doesNotContainKey("content");
	}

	@Test
	void createCategoryReturns201WithLocationHeader() {
		Map<String, Object> headers = asMap(response("/api/v1/categories", "post", "201").get("headers"), "headers 201");
		assertThat(asMap(headers.get("Location"), "Location").get("schema")).isNotNull();
	}

	@Test
	void createAndUpdateCategoryBodiesAreRequiredJson() {
		Map<String, Object> create = asMap(operation("/api/v1/categories", "post").get("requestBody"), "requestBody");
		assertThat(create.get("required")).isEqualTo(true);
		assertThat(contentSchemaRef(create, JSON)).isEqualTo("#/components/schemas/CreateCategoryCommand");
		Map<String, Object> update = asMap(operation(CATEGORY_ITEM_PATH, "patch").get("requestBody"), "requestBody");
		assertThat(update.get("required")).isEqualTo(true);
		assertThat(contentSchemaRef(update, JSON)).isEqualTo("#/components/schemas/UpdateCategoryCommand");
	}

	@Test
	void createCategoryCommandRequiresNameTypeAndColorWithNameOneToSixty() {
		assertThat(requiredOf(schema("CreateCategoryCommand"))).containsExactlyInAnyOrder("name", "type", "color");
		Map<String, Object> name = property("CreateCategoryCommand", "name");
		assertThat(number(name.get("minLength"))).isEqualTo(1);
		assertThat(number(name.get("maxLength"))).isEqualTo(60);
		assertThat(enumOf(property("CreateCategoryCommand", "type"))).containsExactly("INCOME", "EXPENSE");
		assertThat(property("CreateCategoryCommand", "color").get("pattern")).isEqualTo("^#[0-9A-F]{6}$");
	}

	@Test
	void updateCategoryCommandHasOptionalFieldsAndMinPropertiesOne() {
		Map<String, Object> schema = schema("UpdateCategoryCommand");
		assertThat(requiredOf(schema)).isEmpty();
		assertThat(number(schema.get("minProperties"))).isEqualTo(1);
		assertThat(asMap(schema.get("properties"), "props").keySet()).containsExactlyInAnyOrder("name", "color");
		assertThat(number(property("UpdateCategoryCommand", "name").get("maxLength"))).isEqualTo(60);
		assertThat(property("UpdateCategoryCommand", "color").get("pattern")).isEqualTo("^#[0-9A-F]{6}$");
	}

	@Test
	void categoryQueryRequiresUsageFieldsAndListItemsReferenceIt() {
		assertThat(requiredOf(schema("CategoryQuery")))
				.containsExactlyInAnyOrder("code", "name", "type", "color", "transactionCount", "total", "currency");
		Map<String, Object> items = asMap(property("CategoryListResponse", "items").get("items"), "items");
		assertThat(items.get("$ref")).isEqualTo("#/components/schemas/CategoryQuery");
	}

	@Test
	void notFoundAndConflictResponsesAreMappedPerOperation() {
		Map<String, Object> patch = asMap(operation(CATEGORY_ITEM_PATH, "patch").get("responses"), "r");
		Map<String, Object> del = asMap(operation(CATEGORY_ITEM_PATH, "delete").get("responses"), "r");
		Map<String, Object> post = asMap(operation("/api/v1/categories", "post").get("responses"), "r");
		for (Map<String, Object> r : List.of(patch, del)) {
			assertThat(asMap(r.get("404"), "404").get("$ref")).isEqualTo("#/components/responses/NotFound");
			assertThat(asMap(r.get("409"), "409").get("$ref")).isEqualTo("#/components/responses/Conflict");
		}
		assertThat(asMap(post.get("409"), "409").get("$ref")).isEqualTo("#/components/responses/Conflict");
		assertThat(post).doesNotContainKey("404");
	}

	@ParameterizedTest(name = "{0} = {1} {2} [tag {3}]")
	@MethodSource("expectedOperations")
	void operationHasExpectedOperationIdAndTag(String operationId, String method, String path, String tag) {
		Map<String, Object> op = operation(path, method);
		assertThat(op.get("operationId")).isEqualTo(operationId);
		assertThat((List<String>) op.get("tags")).containsExactly(tag);
	}

	@Test
	void everyOperationTagIsDeclaredAtTopLevel() {
		List<String> declared = ((List<Map<String, Object>>) spec.get("tags")).stream()
				.map(t -> (String) t.get("name"))
				.toList();
		assertThat(declared).contains("Ping", "Categories", "Transactions", "Statistics");
		for (Expected e : EXPECTED) {
			assertThat(declared).contains(e.tag());
		}
	}

	@Test
	void everyLocalRefResolvesToAComponent() {
		Set<String> refs = new TreeSet<>();
		collectRefs(spec, refs);
		assertThat(refs).isNotEmpty();
		for (String ref : refs) {
			assertThat(lookup(ref)).as("ref %s", ref).isNotNull();
		}
	}

	// ---------------------------------------------------------------- ping y respuestas de exito

	@Test
	void pingReturnsStatusUp() {
		Map<String, Object> schema = resolveSchemaOf(response("/api/v1/ping", "get", "200"));
		assertThat(requiredOf(schema)).containsExactly("status");
		assertThat(enumOf(property("PingResponse", "status"))).containsExactly("UP");
	}

	@ParameterizedTest(name = "{0} {1} {2} -> {3}")
	@MethodSource("successResponses")
	void successResponseReferencesExpectedSchema(String method, String path, String code, String schemaName) {
		Map<String, Object> response = response(path, method, code);
		assertThat(contentSchemaRef(response, JSON)).isEqualTo("#/components/schemas/" + schemaName);
	}

	@Test
	void createTransactionReturns201WithLocationHeader() {
		Map<String, Object> response = response("/api/v1/transactions", "post", "201");
		Map<String, Object> headers = asMap(response.get("headers"), "headers 201");
		assertThat(asMap(headers.get("Location"), "Location").get("schema")).isNotNull();
	}

	@Test
	void responseSchemasDeclareTheirRequiredFields() {
		Map<String, List<String>> expected = Map.of(
				"TransactionResponse", List.of("id", "type", "amount", "signedAmount", "currency",
						"description", "date", "category", "createdAt"),
				"TransactionPageResponse", List.of("period", "items", "page", "size", "totalElements", "totalPages"),
				"PeriodSummaryResponse", List.of("period", "currency", "totalIncome", "totalExpense", "balance"),
				"CategoryBreakdownResponse", List.of("period", "currency", "groups"),
				"CategoryListResponse", List.of("items"),
				"Category", List.of("code", "name", "type", "color"));
		expected.forEach((name, required) ->
				assertThat(requiredOf(schema(name))).as("required de %s", name)
						.containsExactlyInAnyOrderElementsOf(required));
	}

	// ---------------------------------------------------------------- CreateTransactionRequest

	@Test
	void createTransactionRequiresOnlyTypeAmountCategoryCodeAndDescription() {
		Map<String, Object> schema = schema("CreateTransactionRequest");
		assertThat(requiredOf(schema))
				.containsExactlyInAnyOrder("type", "amount", "categoryCode", "description")
				.doesNotContain("date");
	}

	@Test
	void createTransactionDeclaresOptionalDateField() {
		Map<String, Object> date = property("CreateTransactionRequest", "date");
		assertThat(date.get("type")).isEqualTo("string");
		assertThat(date.get("format")).isEqualTo("date");
	}

	@Test
	void createTransactionTypeReferencesIncomeAndExpenseEnum() {
		assertThat(enumOf(property("CreateTransactionRequest", "type")))
				.containsExactly("INCOME", "EXPENSE");
	}

	@Test
	void createTransactionAmountBoundsAreDeclared() {
		Map<String, Object> amount = property("CreateTransactionRequest", "amount");
		assertThat(amount.get("type")).isEqualTo("number");
		assertThat(number(amount.get("minimum"))).isEqualTo(0.01);
		assertThat(number(amount.get("maximum"))).isEqualTo(999999999.99);
	}

	@Test
	void createTransactionDescriptionLengthIsOneToSixty() {
		Map<String, Object> description = property("CreateTransactionRequest", "description");
		assertThat(number(description.get("minLength"))).isEqualTo(1);
		assertThat(number(description.get("maxLength"))).isEqualTo(60);
	}

	@Test
	void createTransactionCategoryCodeLengthIsOneToThirtyTwo() {
		Map<String, Object> categoryCode = property("CreateTransactionRequest", "categoryCode");
		assertThat(number(categoryCode.get("minLength"))).isEqualTo(1);
		assertThat(number(categoryCode.get("maxLength"))).isEqualTo(32);
	}

	@Test
	void createTransactionBodyIsRequiredJson() {
		Map<String, Object> body = asMap(operation("/api/v1/transactions", "post").get("requestBody"), "requestBody");
		assertThat(body.get("required")).isEqualTo(true);
		assertThat(contentSchemaRef(body, JSON)).isEqualTo("#/components/schemas/CreateTransactionRequest");
	}

	@Test
	void createTransactionExamplesRespectDeclaredConstraints() {
		Map<String, Object> body = asMap(operation("/api/v1/transactions", "post").get("requestBody"), "requestBody");
		Map<String, Object> examples = asMap(asMap(asMap(body.get("content"), "content").get(JSON), "json")
				.get("examples"), "examples");
		assertThat(examples).isNotEmpty();
		for (Object raw : examples.values()) {
			Map<String, Object> value = asMap(asMap(raw, "example").get("value"), "example.value");
			assertThat(enumOf(property("CreateTransactionRequest", "type")))
					.contains(String.valueOf(value.get("type")));
			double amount = number(value.get("amount"));
			assertThat(amount).isBetween(0.01, 999999999.99);
			String description = String.valueOf(value.get("description"));
			assertThat(description.length()).isBetween(1, 60);
			assertThat(String.valueOf(value.get("categoryCode")).length()).isBetween(1, 32);
		}
		assertThat(examples).containsKeys("withoutDate", "withDate");
	}

	// ---------------------------------------------------------------- paginacion y periodo

	@Test
	void pageDeclaresMinimumZeroAndDefaultZero() {
		Map<String, Object> schema = paramSchema("/api/v1/transactions", "get", "page");
		assertThat(schema.get("type")).isEqualTo("integer");
		assertThat(number(schema.get("minimum"))).isEqualTo(0);
		assertThat(number(schema.get("default"))).isEqualTo(0);
		assertThat(isRequired(param("/api/v1/transactions", "get", "page"))).isFalse();
	}

	@Test
	void sizeDeclaresRangeOneToHundredAndDefaultTwenty() {
		Map<String, Object> schema = paramSchema("/api/v1/transactions", "get", "size");
		assertThat(schema.get("type")).isEqualTo("integer");
		assertThat(number(schema.get("minimum"))).isEqualTo(1);
		assertThat(number(schema.get("maximum"))).isEqualTo(100);
		assertThat(number(schema.get("default"))).isEqualTo(20);
		assertThat(isRequired(param("/api/v1/transactions", "get", "size"))).isFalse();
	}

	@ParameterizedTest(name = "yearMonth en {0} {1}")
	@MethodSource("periodOperations")
	void yearMonthIsOptionalQueryWithDeclaredPattern(String method, String path) {
		Map<String, Object> param = param(path, method, "yearMonth");
		assertThat(param.get("in")).isEqualTo("query");
		assertThat(isRequired(param)).isFalse();
		assertThat(yearMonthPattern(path, method)).isEqualTo("^\\d{4}-(0[1-9]|1[0-2])$");
	}

	@ParameterizedTest(name = "from/to en {0} {1}")
	@MethodSource("periodOperations")
	void fromAndToAreOptionalDateQueries(String method, String path) {
		for (String name : List.of("from", "to")) {
			Map<String, Object> param = param(path, method, name);
			assertThat(param.get("in")).as(name).isEqualTo("query");
			assertThat(isRequired(param)).as(name).isFalse();
			assertThat(paramSchema(path, method, name).get("format")).as(name).isEqualTo("date");
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"2026-12", "2026-01", "2026-09", "2028-02"})
	void yearMonthPatternAcceptsNaturalMonths(String value) {
		assertThat(matchesYearMonth(value)).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = {"2026-13", "2026-00", "2026-1", "26-12", "2026-12-01", "2026/12", " 2026-12", "2026-12\n"})
	void yearMonthPatternRejectsInvalidValues(String value) {
		assertThat(matchesYearMonth(value)).isFalse();
	}

	@ParameterizedTest(name = "type en {0} {1}")
	@MethodSource("typeFilterOperations")
	void typeFilterIsOptionalTransactionTypeEnum(String method, String path) {
		Map<String, Object> param = param(path, method, "type");
		assertThat(param.get("in")).isEqualTo("query");
		assertThat(isRequired(param)).isFalse();
		assertThat(enumOf(paramSchema(path, method, "type"))).containsExactly("INCOME", "EXPENSE");
	}

	@Test
	void periodSummaryHasNoTypeFilter() {
		assertThat(paramNames("/api/v1/transactions/summary", "get")).doesNotContain("type");
	}

	@Test
	void listTransactionsExposesPeriodPagingAndTypeParameters() {
		assertThat(paramNames("/api/v1/transactions", "get"))
				.containsExactlyInAnyOrder("yearMonth", "from", "to", "type", "page", "size");
	}

	@ParameterizedTest
	@ValueSource(strings = {"#A23E28", "#000000", "#C85A42"})
	void colorPatternAcceptsUppercaseHex(String value) {
		assertThat(Pattern.matches(colorPattern(), value)).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = {"#a23e28", "A23E28", "#A23E2", "#A23E289", "#GGGGGG", "#A23E28 "})
	void colorPatternRejectsLowercaseAndMalformedValues(String value) {
		assertThat(Pattern.matches(colorPattern(), value)).isFalse();
	}

	@Test
	void colorPatternIsDeclaredOnCategoryRefAndBreakdownItem() {
		assertThat(property("Category", "color").get("pattern")).isEqualTo("^#[0-9A-F]{6}$");
		assertThat(property("CategoryRef", "color").get("pattern")).isEqualTo("^#[0-9A-F]{6}$");
		assertThat(property("CategoryBreakdownItem", "color").get("pattern")).isEqualTo("^#[0-9A-F]{6}$");
	}

	// ---------------------------------------------------------------- errores

	@ParameterizedTest(name = "{0} {1} declara {2}")
	@MethodSource("operationsWithExpectedErrors")
	void operationDeclaresExpectedErrorResponses(String method, String path, List<String> codes) {
		assertThat(asMap(operation(path, method).get("responses"), "responses").keySet())
				.containsAll(codes);
	}

	@Test
	void noOperationDeclares422AndUnprocessableEntityComponentIsGone() {
		for (Expected e : EXPECTED) {
			boolean has422 = asMap(operation(e.path(), e.method()).get("responses"), "responses")
					.containsKey("422");
			assertThat(has422).as("422 en %s", e.operationId()).isFalse();
		}
		assertThat(rawText).doesNotContain("UnprocessableEntity");
	}

	@Test
	void notFoundResponseMentionsCategoryNotFound() {
		Map<String, Object> notFound = asMap(
				asMap(asMap(spec.get("components"), "components").get("responses"), "responses").get("NotFound"),
				"NotFound");
		assertThat(String.valueOf(notFound.get("description"))).contains("CATEGORY_NOT_FOUND");
		assertThat(notFound.toString()).contains("CATEGORY_NOT_FOUND");
	}

	@Test
	void createTransactionDeclaresNotFoundReference() {
		Map<String, Object> r = asMap(operation("/api/v1/transactions", "post").get("responses"), "r");
		assertThat(asMap(r.get("404"), "404").get("$ref")).isEqualTo("#/components/responses/NotFound");
	}

	@Test
	void everyErrorResponseIsProblemJsonReferencingProblemSchema() {
		int checked = 0;
		for (String path : PATHS) {
			for (String method : methodsOf(path)) {
				Map<String, Object> responses = asMap(operation(path, method).get("responses"), "responses");
				for (Map.Entry<String, Object> entry : responses.entrySet()) {
					if (Integer.parseInt(entry.getKey()) < 400) {
						continue;
					}
					Map<String, Object> response = resolve(asMap(entry.getValue(), "response"));
					Map<String, Object> content = asMap(response.get("content"), "content " + entry.getKey());
					assertThat(content.keySet()).as("content de %s %s %s", method, path, entry.getKey())
							.containsExactly(PROBLEM_JSON);
					assertThat(contentSchemaRef(response, PROBLEM_JSON))
							.as("schema de %s %s %s", method, path, entry.getKey())
							.isEqualTo("#/components/schemas/Problem");
					checked++;
				}
			}
		}
		assertThat(checked).isGreaterThanOrEqualTo(10);
	}

	@Test
	void problemSchemaRequiresStatusAndCodeAndDeclaresErrors() {
		Map<String, Object> problem = schema("Problem");
		assertThat(requiredOf(problem)).containsExactlyInAnyOrder("status", "code");
		assertThat(asMap(problem.get("properties"), "props").keySet())
				.contains("type", "title", "status", "detail", "instance", "code", "errors");
		Map<String, Object> errors = property("Problem", "errors");
		assertThat(errors.get("type")).isEqualTo("array");
		assertThat(requiredOf(resolve(asMap(errors.get("items"), "items"))))
				.containsExactlyInAnyOrder("field", "message");
	}

	@Test
	void errorCodesInContractAreExactlyThePlannedCatalogue() {
		Set<String> used = new TreeSet<>();
		Matcher m = Pattern.compile("(?m)^[ \\t]*code:[ \\t]*([A-Z_]+)[ \\t]*$").matcher(rawText);
		while (m.find()) {
			used.add(m.group(1));
		}
		assertThat(used).isNotEmpty().isSubsetOf(PLANNED_ERROR_CODES);
		assertThat(used).containsAll(List.of("VALIDATION_ERROR", "INVALID_PERIOD", "CATEGORY_NOT_FOUND",
				"CATEGORY_ALREADY_EXISTS", "CATEGORY_IN_USE", "TRANSACTION_NOT_FOUND", "INTERNAL_ERROR"));
	}

	@Test
	void forbiddenErrorCodesAreAbsent() {
		assertThat(rawText).doesNotContain("CATEGORY_TYPE_MISMATCH");
	}

	// ---------------------------------------------------------------- codigo generado (opcional)

	@Test
	void generatedApiInterfacesExistForEachTag() {
		Path apiDir = Path.of("target", "generated-sources", "openapi", "src", "main", "java",
				"com", "myexpenses", "monolith", "infrastructure", "rest", "api");
		assertThat(apiDir).as("directorio de API generada").isDirectory();
		for (String name : List.of("PingApi", "CategoriesApi", "TransactionsApi", "StatisticsApi")) {
			assertThat(apiDir.resolve(name + ".java")).as(name).exists();
		}
	}

	// ---------------------------------------------------------------- helpers

	static Stream<Arguments> expectedOperations() {
		return EXPECTED.stream().map(e -> Arguments.of(e.operationId(), e.method(), e.path(), e.tag()));
	}

	static Stream<Arguments> successResponses() {
		return Stream.of(
				Arguments.of("get", "/api/v1/ping", "200", "PingResponse"),
				Arguments.of("get", "/api/v1/categories", "200", "CategoryListResponse"),
				Arguments.of("post", "/api/v1/categories", "201", "Category"),
				Arguments.of("patch", "/api/v1/categories/{type}/{code}", "200", "Category"),
				Arguments.of("post", "/api/v1/transactions", "201", "TransactionResponse"),
				Arguments.of("get", "/api/v1/transactions", "200", "TransactionPageResponse"),
				Arguments.of("get", "/api/v1/transactions/summary", "200", "PeriodSummaryResponse"),
				Arguments.of("get", "/api/v1/transactions/{id}", "200", "TransactionResponse"),
				Arguments.of("put", "/api/v1/transactions/{id}", "200", "TransactionResponse"),
				Arguments.of("get", "/api/v1/transactions/by-category", "200", "CategoryBreakdownResponse"));
	}

	static Stream<Arguments> periodOperations() {
		return Stream.of(
				Arguments.of("get", "/api/v1/categories"),
				Arguments.of("get", "/api/v1/transactions"),
				Arguments.of("get", "/api/v1/transactions/summary"),
				Arguments.of("get", "/api/v1/transactions/by-category"));
	}

	static Stream<Arguments> typeFilterOperations() {
		return Stream.of(
				Arguments.of("get", "/api/v1/categories"),
				Arguments.of("get", "/api/v1/transactions"),
				Arguments.of("get", "/api/v1/transactions/by-category"));
	}

	static Stream<Arguments> operationsWithExpectedErrors() {
		return Stream.of(
				Arguments.of("get", "/api/v1/categories", List.of("400", "500")),
				Arguments.of("post", "/api/v1/categories", List.of("400", "409", "500")),
				Arguments.of("patch", "/api/v1/categories/{type}/{code}", List.of("400", "404", "409", "500")),
				Arguments.of("delete", "/api/v1/categories/{type}/{code}", List.of("400", "404", "409", "500")),
				Arguments.of("post", "/api/v1/transactions", List.of("400", "404", "500")),
				Arguments.of("get", "/api/v1/transactions", List.of("400", "500")),
				Arguments.of("get", "/api/v1/transactions/summary", List.of("400", "500")),
				Arguments.of("get", "/api/v1/transactions/{id}", List.of("400", "404", "500")),
				Arguments.of("put", "/api/v1/transactions/{id}", List.of("400", "404", "500")),
				Arguments.of("delete", "/api/v1/transactions/{id}", List.of("400", "404", "500")),
				Arguments.of("get", "/api/v1/transactions/by-category", List.of("400", "500")));
	}

	private static boolean matchesYearMonth(String value) {
		return Pattern.matches(yearMonthPattern("/api/v1/transactions", "get"), value);
	}

	private static String yearMonthPattern(String path, String method) {
		return (String) paramSchema(path, method, "yearMonth").get("pattern");
	}

	private static String colorPattern() {
		return (String) property("Category", "color").get("pattern");
	}

	private static Map<String, Object> operation(String path, String method) {
		Map<String, Object> pathItem = asMap(asMap(spec.get("paths"), "paths").get(path), path);
		return asMap(pathItem.get(method), method + " " + path);
	}

	private static List<String> methodsOf(String path) {
		Map<String, Object> pathItem = asMap(asMap(spec.get("paths"), "paths").get(path), path);
		return pathItem.keySet().stream().filter(HTTP_METHODS::contains).sorted().toList();
	}

	private static Map<String, Object> response(String path, String method, String code) {
		Map<String, Object> responses = asMap(operation(path, method).get("responses"), "responses");
		return resolve(asMap(responses.get(code), "respuesta " + code));
	}

	private static Map<String, Object> param(String path, String method, String name) {
		List<Object> params = (List<Object>) operation(path, method).get("parameters");
		assertThat(params).as("parametros de %s %s", method, path).isNotNull();
		return params.stream()
				.map(p -> resolve(asMap(p, "parametro")))
				.filter(p -> name.equals(p.get("name")))
				.findFirst()
				.orElseThrow(() -> new AssertionError("parametro " + name + " no existe en " + method + " " + path));
	}

	private static Set<String> paramNames(String path, String method) {
		List<Object> params = (List<Object>) operation(path, method).get("parameters");
		Set<String> names = new TreeSet<>();
		for (Object p : params) {
			names.add((String) resolve(asMap(p, "parametro")).get("name"));
		}
		return names;
	}

	private static Map<String, Object> paramSchema(String path, String method, String name) {
		return resolve(asMap(param(path, method, name).get("schema"), "schema de " + name));
	}

	private static boolean isRequired(Map<String, Object> param) {
		return Boolean.TRUE.equals(param.get("required"));
	}

	private static Map<String, Object> schema(String name) {
		return resolve(asMap(lookup("#/components/schemas/" + name), name));
	}

	private static Map<String, Object> resolveSchemaOf(Map<String, Object> response) {
		return resolve(asMap(asMap(asMap(response.get("content"), "content").get(JSON), "json").get("schema"), "schema"));
	}

	private static Map<String, Object> property(String schemaName, String property) {
		Map<String, Object> props = asMap(schema(schemaName).get("properties"), "properties de " + schemaName);
		return resolve(asMap(props.get(property), schemaName + "." + property));
	}

	private static List<String> requiredOf(Map<String, Object> schema) {
		Object required = schema.get("required");
		return required == null ? List.of() : (List<String>) required;
	}

	private static List<String> enumOf(Map<String, Object> schema) {
		Object values = schema.get("enum");
		assertThat(values).as("enum declarado").isNotNull();
		return (List<String>) values;
	}

	private static String contentSchemaRef(Map<String, Object> node, String mediaType) {
		Map<String, Object> content = asMap(node.get("content"), "content");
		Map<String, Object> media = asMap(content.get(mediaType), "media " + mediaType);
		return (String) asMap(media.get("schema"), "schema " + mediaType).get("$ref");
	}

	private static double number(Object value) {
		assertThat(value).as("valor numerico").isInstanceOf(Number.class);
		return ((Number) value).doubleValue();
	}

	private static Map<String, Object> resolve(Map<String, Object> node) {
		Object ref = node.get("$ref");
		if (ref == null) {
			return node;
		}
		return resolve(asMap(lookup((String) ref), (String) ref));
	}

	private static Object lookup(String ref) {
		assertThat(ref).startsWith("#/");
		Object current = spec;
		for (String part : ref.substring(2).split("/")) {
			current = asMap(current, ref).get(part);
		}
		assertThat(current).as("ref sin resolver: %s", ref).isNotNull();
		return current;
	}

	private static void collectRefs(Object node, Set<String> refs) {
		if (node instanceof Map<?, ?> map) {
			for (Map.Entry<?, ?> e : map.entrySet()) {
				if ("$ref".equals(e.getKey())) {
					refs.add((String) e.getValue());
				} else {
					collectRefs(e.getValue(), refs);
				}
			}
		} else if (node instanceof Collection<?> list) {
			for (Object item : list) {
				collectRefs(item, refs);
			}
		}
	}

	private static Map<String, Object> asMap(Object node, String where) {
		assertThat(node).as("se esperaba un objeto YAML en %s", where).isInstanceOf(Map.class);
		return (Map<String, Object>) node;
	}
}
