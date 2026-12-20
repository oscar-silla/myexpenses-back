package com.myexpenses.monolith.bootstrap.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.myexpenses.monolith.application.common.stereotype.ApplicationService;
import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.function.BiPredicate;
import java.util.regex.Pattern;

/** Reglas de .claude/rules/02-application-layer.md, reutilizables contra codigo real y fixtures. */
final class ApplicationLayerRules {

	static final String IN_PORT = "..application.in.port..";
	static final String TECH_REGEX = ".*(Jpa|Mongo|Sql|Postgres|Hibernate|Rest|Http|Kafka|Redis|Jdbc).*";

	private ApplicationLayerRules() {
	}

	static final ArchRule USE_CASE_NOT_USE_USE_CASE = classes().that().areAnnotatedWith(UseCase.class)
			.should(noDirectDependency("depend on another @UseCase",
					(origin, target) -> target.isAnnotatedWith(UseCase.class)));

	static final ArchRule USE_CASE_ONLY_OWN_IN_PORTS = classes().that().areAnnotatedWith(UseCase.class)
			.should(noDirectDependency("depend on an in.port it does not implement",
					(origin, target) -> target.getPackageName().contains(".application.in.port")
							&& !origin.getAllRawInterfaces().contains(target)));

	static final ArchRule SERVICE_NOT_USE_SERVICE = classes().that().areAnnotatedWith(ApplicationService.class)
			.should(noDirectDependency("depend on another @ApplicationService",
					(origin, target) -> target.isAnnotatedWith(ApplicationService.class)));

	static final ArchRule SERVICE_NOT_USE_USE_CASE_OR_IN_PORT = classes().that()
			.areAnnotatedWith(ApplicationService.class)
			.should(noDirectDependency("depend on a @UseCase or an in.port",
					(origin, target) -> target.isAnnotatedWith(UseCase.class)
							|| target.getPackageName().contains(".application.in.port")));

	static final ArchRule USE_CASE_ONLY_IN_USECASE_PACKAGE = classes().that().areAnnotatedWith(UseCase.class)
			.should().resideInAPackage("..in.usecase..");

	static final ArchRule SERVICE_ONLY_IN_SERVICE_PACKAGE = classes().that()
			.areAnnotatedWith(ApplicationService.class).should().resideInAPackage("..in.service..");

	static final ArchRule PORTS_WITHOUT_TECHNOLOGY_IN_NAME = classes().that()
			.resideInAPackage("..application..port..")
			.should(new ArchCondition<JavaClass>("not contain a technology in their simple name " + TECH_REGEX) {
				private final Pattern pattern = Pattern.compile(TECH_REGEX);

				@Override
				public void check(JavaClass item, ConditionEvents events) {
					if (item.getSimpleName().isEmpty() || item.getPackageName().endsWith("package-info")) {
						return;
					}
					if (pattern.matcher(item.getSimpleName()).matches()) {
						events.add(SimpleConditionEvent.violated(item,
								item.getName() + " has a technology in its port name"));
					}
				}
			});

	/** Regla 3: sin Spring (salvo {@code transaction.annotation}), JPA, servlet, infraestructura ni bootstrap. */
	static ArchRule applicationFrameworkFree(String applicationPackage) {
		return noClasses().that().resideInAPackage(applicationPackage)
				.should().dependOnClassesThat(
						JavaClass.Predicates.resideInAPackage("org.springframework..")
								.and(DescribedPredicate.not(JavaClass.Predicates
										.resideInAPackage("org.springframework.transaction.annotation..")))
								.or(JavaClass.Predicates.resideInAnyPackage("jakarta.persistence..",
										"jakarta.servlet..", "..infrastructure..", "..bootstrap..")));
	}

	static final String TRANSACTIONAL ="org.springframework.transaction.annotation.Transactional";

	/** {@code @Transactional} (clase o metodos) solo en clases {@code @UseCase} de application. */
	static final ArchRule TRANSACTIONAL_ONLY_IN_USE_CASES = classes().that()
			.resideInAPackage("..application..")
			.should(new ArchCondition<JavaClass>("use @Transactional only when annotated with @UseCase") {
				@Override
				public void check(JavaClass item, ConditionEvents events) {
					boolean transactional = item.isAnnotatedWith(TRANSACTIONAL)
							|| item.getMethods().stream().anyMatch(m -> m.isAnnotatedWith(TRANSACTIONAL));
					if (transactional && !item.isAnnotatedWith(UseCase.class)) {
						events.add(SimpleConditionEvent.violated(item,
								item.getName() + " uses @Transactional but is not a @UseCase"));
					}
				}
			});

	/** {@code @Transactional} nunca en un {@code @ApplicationService}. */
	static final ArchRule SERVICE_NOT_TRANSACTIONAL = classes().that().areAnnotatedWith(ApplicationService.class)
			.should(new ArchCondition<JavaClass>("not use @Transactional") {
				@Override
				public void check(JavaClass item, ConditionEvents events) {
					boolean transactional = item.isAnnotatedWith(TRANSACTIONAL)
							|| item.getMethods().stream().anyMatch(m -> m.isAnnotatedWith(TRANSACTIONAL));
					if (transactional) {
						events.add(SimpleConditionEvent.violated(item,
								item.getName() + " is an @ApplicationService and uses @Transactional"));
					}
				}
			});

	static final ArchRule OUT_PORTS_WITHOUT_REPOSITORY_SUFFIX = classes().that()
			.resideInAPackage("..application.out.port..").should().haveSimpleNameNotEndingWith("RepositoryPort")
			.as("out ports should not end with RepositoryPort (use the PersistencePort suffix)");

	static ArchCondition<JavaClass> noDirectDependency(String description,
			BiPredicate<JavaClass, JavaClass> forbidden) {
		return new ArchCondition<>("not " + description) {
			@Override
			public void check(JavaClass item, ConditionEvents events) {
				JavaClass self = topLevel(item);
				for (Dependency dep : item.getDirectDependenciesFromSelf()) {
					JavaClass target = dep.getTargetClass();
					if (topLevel(target).equals(self)) {
						continue; // si mismo o clases anidadas
					}
					if (forbidden.test(item, target)) {
						events.add(SimpleConditionEvent.violated(dep, dep.getDescription()));
					}
				}
			}
		};
	}

	static JavaClass topLevel(JavaClass c) {
		JavaClass current = c;
		while (current.getEnclosingClass().isPresent()) {
			current = current.getEnclosingClass().get();
		}
		return current;
	}

}
