package com.myexpenses.monolith.bootstrap.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Demuestra que las reglas 7 y 8 detectan violaciones reales (no pasan en vacio),
 * usando fixtures en com.myexpenses.monolith.archfixtures (fuera del import principal).
 */
class ApplicationRulesNegativeTest {

	private static JavaClasses fixtures;

	@BeforeAll
	static void importFixtures() {
		fixtures = new ClassFileImporter().importPackages("com.myexpenses.monolith.archfixtures");
		assertThat(fixtures).isNotEmpty();
	}

	private static List<String> details(ArchRule rule) {
		EvaluationResult result = rule.evaluate(fixtures);
		assertThat(result.hasViolation()).as(rule.getDescription()).isTrue();
		return result.getFailureReport().getDetails();
	}

	private static void assertFlags(ArchRule rule, String offender, String... innocents) {
		List<String> details = details(rule);
		assertThat(details).anyMatch(d -> d.contains(offender));
		for (String innocent : innocents) {
			assertThat(details).noneMatch(d -> d.contains(innocent));
		}
		assertThrows(AssertionError.class, () -> rule.check(fixtures));
	}

	@Test
	void useCaseUsingUseCaseIsRejected() {
		assertFlags(ApplicationLayerRules.USE_CASE_NOT_USE_USE_CASE, "BadUseCaseCallsUseCase",
				"GoodUseCase", "BadUseCaseUsesForeignPort");
	}

	@Test
	void useCaseUsingForeignInPortIsRejectedButOwnPortAllowed() {
		assertFlags(ApplicationLayerRules.USE_CASE_ONLY_OWN_IN_PORTS, "BadUseCaseUsesForeignPort", "GoodUseCase");
		assertThat(details(ApplicationLayerRules.USE_CASE_ONLY_OWN_IN_PORTS))
				.noneMatch(d -> d.contains("OwnPort") && d.contains("GoodUseCase"));
	}

	@Test
	void serviceUsingServiceIsRejectedButNestedClassAllowed() {
		assertFlags(ApplicationLayerRules.SERVICE_NOT_USE_SERVICE, "BadServiceCallsService", "GoodService");
	}

	@Test
	void serviceUsingUseCaseOrInPortIsRejected() {
		List<String> details = details(ApplicationLayerRules.SERVICE_NOT_USE_USE_CASE_OR_IN_PORT);
		assertThat(details).anyMatch(d -> d.contains("BadServiceCallsUseCase"));
		assertThat(details).anyMatch(d -> d.contains("BadServiceUsesInPort"));
		assertThat(details).noneMatch(d -> d.contains("GoodService"));
		assertThrows(AssertionError.class, () -> ApplicationLayerRules.SERVICE_NOT_USE_USE_CASE_OR_IN_PORT.check(fixtures));
	}

	@Test
	void misplacedStereotypesAreRejected() {
		assertFlags(ApplicationLayerRules.USE_CASE_ONLY_IN_USECASE_PACKAGE, "MisplacedUseCase", "GoodUseCase");
		assertFlags(ApplicationLayerRules.SERVICE_ONLY_IN_SERVICE_PACKAGE, "MisplacedService", "GoodService");
	}

	@Test
	void transactionalOutsideUseCaseIsRejectedButUseCaseAllowed() {
		assertFlags(ApplicationLayerRules.TRANSACTIONAL_ONLY_IN_USE_CASES, "TransactionalService",
				"TransactionalUseCase", "GoodUseCase");
		List<String> details = details(ApplicationLayerRules.TRANSACTIONAL_ONLY_IN_USE_CASES);
		assertThat(details).anyMatch(d -> d.contains("PlainTransactionalClass"));
		assertThat(details).anyMatch(d -> d.contains("TransactionalAnnotationUser"));
	}

	@Test
	void transactionalApplicationServiceIsRejected() {
		assertFlags(ApplicationLayerRules.SERVICE_NOT_TRANSACTIONAL, "TransactionalService",
				"GoodService", "TransactionalUseCase");
	}

	@Test
	void springOtherThanTransactionAnnotationIsRejectedInApplication() {
		ArchRule rule = ApplicationLayerRules.applicationFrameworkFree("..archfixtures.application..");
		assertFlags(rule, "SpringComponentUser", "TransactionalUseCase", "TransactionalAnnotationUser",
				"PlainTransactionalClass", "GoodUseCase");
	}

	@Test
	void portsWithTechnologyInNameAreRejected() {
		assertFlags(ApplicationLayerRules.PORTS_WITHOUT_TECHNOLOGY_IN_NAME, "JpaUserPersistencePort",
				"CleanPersistencePort", "OwnPort");
		assertThat(details(ApplicationLayerRules.PORTS_WITHOUT_TECHNOLOGY_IN_NAME))
				.anyMatch(d -> d.contains("RestClientPort"));
	}

	@Test
	void outPortsWithRepositorySuffixAreRejected() {
		assertFlags(ApplicationLayerRules.OUT_PORTS_WITHOUT_REPOSITORY_SUFFIX, "LegacyRepositoryPort",
				"CleanPersistencePort", "JpaUserPersistencePort", "RestClientPort");
	}
}
