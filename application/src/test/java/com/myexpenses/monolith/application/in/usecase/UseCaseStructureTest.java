package com.myexpenses.monolith.application.in.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.application.in.port.CreateCategoryInputPort;
import com.myexpenses.monolith.application.in.port.UpdateTransactionInputPort;
import com.myexpenses.monolith.application.in.port.GetTransactionInputPort;
import com.myexpenses.monolith.application.in.port.DeleteTransactionInputPort;
import com.myexpenses.monolith.application.in.port.CreateTransactionInputPort;
import com.myexpenses.monolith.application.in.port.DeleteCategoryInputPort;
import com.myexpenses.monolith.application.in.port.UpdateCategoryInputPort;
import com.myexpenses.monolith.application.in.port.GetCategoryBreakdownInputPort;
import com.myexpenses.monolith.application.in.port.GetPeriodSummaryInputPort;
import com.myexpenses.monolith.application.in.port.ListCategoriesInputPort;
import com.myexpenses.monolith.application.in.port.ListTransactionsInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import java.lang.reflect.Modifier;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UseCaseStructureTest {

	private static final Map<Class<?>, Class<?>> USE_CASES = Map.ofEntries(
			Map.entry(CreateTransactionUseCase.class, CreateTransactionInputPort.class),
			Map.entry(ListTransactionsUseCase.class, ListTransactionsInputPort.class),
			Map.entry(GetPeriodSummaryUseCase.class, GetPeriodSummaryInputPort.class),
			Map.entry(GetCategoryBreakdownUseCase.class, GetCategoryBreakdownInputPort.class),
			Map.entry(ListCategoriesUseCase.class, ListCategoriesInputPort.class),
			Map.entry(CreateCategoryUseCase.class, CreateCategoryInputPort.class),
			Map.entry(UpdateCategoryUseCase.class, UpdateCategoryInputPort.class),
			Map.entry(DeleteCategoryUseCase.class, DeleteCategoryInputPort.class),
			Map.entry(GetTransactionUseCase.class, GetTransactionInputPort.class),
			Map.entry(UpdateTransactionUseCase.class, UpdateTransactionInputPort.class),
			Map.entry(DeleteTransactionUseCase.class, DeleteTransactionInputPort.class));

	@Test
	void eachUseCaseImplementsItsInputPort() {
		USE_CASES.forEach((useCase, port) -> assertThat(port).isAssignableFrom(useCase));
	}

	@Test
	void noClassIsFinalAndOnlyDeleteCategoryUseCaseIsTransactional() {
		var all = new java.util.ArrayList<Class<?>>(USE_CASES.keySet());
		all.add(CategoryCatalogService.class);
		for (Class<?> c : all) {
			assertThat(Modifier.isFinal(c.getModifiers())).as("%s final", c.getSimpleName()).isFalse();
			if (c.getSimpleName().equals("DeleteCategoryUseCase")) {
				continue;
			}
			assertThat(java.util.Arrays.stream(c.getAnnotations()).map(a -> a.annotationType().getSimpleName()))
					.as("%s annotations", c.getSimpleName()).doesNotContain("Transactional");
			for (var m : c.getDeclaredMethods()) {
				assertThat(java.util.Arrays.stream(m.getAnnotations()).map(a -> a.annotationType().getSimpleName()))
						.as("%s.%s annotations", c.getSimpleName(), m.getName()).doesNotContain("Transactional");
			}
		}
	}
}
