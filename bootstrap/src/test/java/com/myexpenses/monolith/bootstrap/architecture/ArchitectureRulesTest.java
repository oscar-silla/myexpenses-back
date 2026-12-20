package com.myexpenses.monolith.bootstrap.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.GeneralCodingRules;

@AnalyzeClasses(packages = "com.myexpenses.monolith", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureRulesTest {

	private static final String BASE = "com.myexpenses.monolith";

	// 1. Capas
	@ArchTest
	static final ArchRule layers = layeredArchitecture().consideringOnlyDependenciesInLayers()
			.withOptionalLayers(true)
			.layer("Domain").definedBy(BASE + ".domain..")
			.layer("Application").definedBy(BASE + ".application..")
			.layer("Infrastructure").definedBy(BASE + ".infrastructure..")
			.layer("Bootstrap").definedBy(BASE + ".bootstrap..")
			.whereLayer("Bootstrap").mayNotBeAccessedByAnyLayer()
			.whereLayer("Infrastructure").mayOnlyBeAccessedByLayers("Bootstrap")
			.whereLayer("Application").mayOnlyBeAccessedByLayers("Infrastructure", "Bootstrap")
			.whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Infrastructure", "Bootstrap");

	// 2. Domain puro
	@ArchTest
	static final ArchRule domainIsFrameworkFree = noClasses().that().resideInAPackage(BASE + ".domain..")
			.should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..",
					"org.hibernate..", "com.fasterxml..", "org.slf4j..");

	// 3. Application sin framework (salvo @Transactional de spring-tx) ni infraestructura
	@ArchTest
	static final ArchRule applicationIsInfrastructureFree = ApplicationLayerRules
			.applicationFrameworkFree(BASE + ".application..");

	// 3b. @Transactional solo en @UseCase, nunca en @ApplicationService
	@ArchTest
	static final ArchRule transactionalOnlyInUseCases = ApplicationLayerRules.TRANSACTIONAL_ONLY_IN_USE_CASES;
	@ArchTest
	static final ArchRule serviceNotTransactional = ApplicationLayerRules.SERVICE_NOT_TRANSACTIONAL;

	// 4. rest <-> persistence
	@ArchTest
	static final ArchRule restDoesNotUsePersistence = noClasses().that()
			.resideInAPackage("..infrastructure.rest..").should().dependOnClassesThat()
			.resideInAPackage("..infrastructure.persistence..");

	@ArchTest
	static final ArchRule persistenceDoesNotUseRest = noClasses().that()
			.resideInAPackage("..infrastructure.persistence..").should().dependOnClassesThat()
			.resideInAPackage("..infrastructure.rest..");

	// 5. DTOs solo dentro de rest
	@ArchTest
	static final ArchRule dtosOnlyUsedInRest = classes().that().resideInAPackage("..infrastructure.rest.dto..")
			.should().onlyBeAccessed().byClassesThat().resideInAPackage("..infrastructure.rest..");

	// 6. Entidades JPA solo en persistence
	@ArchTest
	static final ArchRule entitiesOnlyInPersistence = classes().that()
			.areAnnotatedWith("jakarta.persistence.Entity").should()
			.resideInAPackage("..infrastructure.persistence..");

	// 7. Reglas 02 (application)
	@ArchTest
	static final ArchRule useCaseNotUseUseCase = ApplicationLayerRules.USE_CASE_NOT_USE_USE_CASE;
	@ArchTest
	static final ArchRule useCaseOnlyOwnInPorts = ApplicationLayerRules.USE_CASE_ONLY_OWN_IN_PORTS;
	@ArchTest
	static final ArchRule serviceNotUseService = ApplicationLayerRules.SERVICE_NOT_USE_SERVICE;
	@ArchTest
	static final ArchRule serviceNotUseUseCaseOrInPort = ApplicationLayerRules.SERVICE_NOT_USE_USE_CASE_OR_IN_PORT;
	@ArchTest
	static final ArchRule useCaseOnlyInUseCasePackage = ApplicationLayerRules.USE_CASE_ONLY_IN_USECASE_PACKAGE;
	@ArchTest
	static final ArchRule serviceOnlyInServicePackage = ApplicationLayerRules.SERVICE_ONLY_IN_SERVICE_PACKAGE;

	// 8. Naming de puertos
	@ArchTest
	static final ArchRule portsWithoutTechnologyInName = ApplicationLayerRules.PORTS_WITHOUT_TECHNOLOGY_IN_NAME;

	@ArchTest
	static final ArchRule outPortsWithoutRepositorySuffix = ApplicationLayerRules.OUT_PORTS_WITHOUT_REPOSITORY_SUFFIX;

	// 9. Reglas generales
	@ArchTest
	static final ArchRule noStandardStreams = GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
	@ArchTest
	static final ArchRule noFieldInjection = GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
	@ArchTest
	static final ArchRule noJavaUtilLogging = GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;
}
