package com.myexpenses.monolith.application.in.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.application.in.port.CreateTransactionInputPort;
import com.myexpenses.monolith.application.in.port.GetCategoryBreakdownInputPort;
import com.myexpenses.monolith.application.in.port.GetPeriodSummaryInputPort;
import com.myexpenses.monolith.application.in.port.ListCategoriesInputPort;
import com.myexpenses.monolith.application.in.port.ListTransactionsInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import java.lang.reflect.Modifier;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UseCaseStructureTest {

	private static final Map<Class<?>, Class<?>> USE_CASES = Map.of(
			CreateTransactionUseCase.class, CreateTransactionInputPort.class,
			ListTransactionsUseCase.class, ListTransactionsInputPort.class,
			GetPeriodSummaryUseCase.class, GetPeriodSummaryInputPort.class,
			GetCategoryBreakdownUseCase.class, GetCategoryBreakdownInputPort.class,
			ListCategoriesUseCase.class, ListCategoriesInputPort.class);

	@Test
	void eachUseCaseImplementsItsInputPort() {
		USE_CASES.forEach((useCase, port) -> assertThat(port).isAssignableFrom(useCase));
	}

	@Test
	void noClassIsFinalNorTransactional() {
		var all = new java.util.ArrayList<Class<?>>(USE_CASES.keySet());
		all.add(CategoryCatalogService.class);
		for (Class<?> c : all) {
			assertThat(Modifier.isFinal(c.getModifiers())).as("%s final", c.getSimpleName()).isFalse();
			assertThat(java.util.Arrays.stream(c.getAnnotations()).map(a -> a.annotationType().getSimpleName()))
					.as("%s annotations", c.getSimpleName()).doesNotContain("Transactional");
			for (var m : c.getDeclaredMethods()) {
				assertThat(java.util.Arrays.stream(m.getAnnotations()).map(a -> a.annotationType().getSimpleName()))
						.doesNotContain("Transactional");
			}
		}
	}
}
