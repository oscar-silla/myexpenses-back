package com.myexpenses.monolith.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.in.usecase.CreateCategoryUseCase;
import com.myexpenses.monolith.application.in.usecase.CreateTransactionUseCase;
import com.myexpenses.monolith.application.in.usecase.UpdateTransactionUseCase;
import com.myexpenses.monolith.application.in.usecase.GetTransactionUseCase;
import com.myexpenses.monolith.application.in.usecase.DeleteTransactionUseCase;
import com.myexpenses.monolith.application.in.usecase.DeleteCategoryUseCase;
import com.myexpenses.monolith.application.in.usecase.UpdateCategoryUseCase;
import com.myexpenses.monolith.application.out.port.CategoryQueryPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryCodeGenerator;
import com.myexpenses.monolith.domain.category.CategoryFactory;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.time.LocalDate;
import org.springframework.transaction.PlatformTransactionManager;
import com.myexpenses.monolith.application.in.usecase.GetCategoryBreakdownUseCase;
import com.myexpenses.monolith.application.in.usecase.GetPeriodSummaryUseCase;
import com.myexpenses.monolith.application.in.usecase.ListCategoriesUseCase;
import com.myexpenses.monolith.application.in.usecase.ListTransactionsUseCase;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.application.out.port.TransactionStatisticsPersistencePort;
import com.myexpenses.monolith.domain.period.DateRangeFactory;
import com.myexpenses.monolith.domain.statistics.LargestRemainderPercentageAllocator;
import com.myexpenses.monolith.domain.statistics.PercentageAllocator;
import com.myexpenses.monolith.domain.transaction.TransactionFactory;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

/** Wiring del ensamblado (T11) en perfil nodb: beans de application, dominio, Clock y stubs. */
class BootstrapWiringTest {

	@SpringBootTest
	@ActiveProfiles("nodb")
	@Nested
	class DefaultConfig {

		@Autowired
		private ApplicationContext context;

		@Test
		void useCasesAndServiceAreBeans() {
			for (Class<?> type : new Class<?>[] {CreateTransactionUseCase.class, GetCategoryBreakdownUseCase.class,
					GetPeriodSummaryUseCase.class, ListCategoriesUseCase.class, ListTransactionsUseCase.class,
					CategoryCatalogService.class, CreateCategoryUseCase.class, UpdateCategoryUseCase.class,
					DeleteCategoryUseCase.class, GetTransactionUseCase.class, UpdateTransactionUseCase.class,
					DeleteTransactionUseCase.class}) {
				assertThat(context.getBeansOfType(type)).as(type.getSimpleName()).hasSize(1);
			}
		}

		@Test
		void domainObjectsAreBeans() {
			assertThat(context.getBean(TransactionFactory.class)).isNotNull();
			assertThat(context.getBean(DateRangeFactory.class)).isNotNull();
			assertThat(context.getBean(PercentageAllocator.class)).isInstanceOf(LargestRemainderPercentageAllocator.class);
		}

		@Test
		void clockUsesEuropeMadridByDefault() {
			assertThat(context.getBean(Clock.class).getZone()).isEqualTo(ZoneId.of("Europe/Madrid"));
		}

		@Test
		void persistencePortsAreNoDbStubsAndNoJpaAdaptersExist() {
			assertThat(context.getBeansOfType(CategoryPersistencePort.class)).hasSize(1);
			assertThat(context.getBeansOfType(TransactionPersistencePort.class)).hasSize(1);
			assertThat(context.getBeansOfType(TransactionStatisticsPersistencePort.class)).hasSize(1);
			Map<String, Object> all = context.getBeansOfType(Object.class);
			assertThat(all.values()).noneMatch(b -> b.getClass().getSimpleName().startsWith("Jpa")
					&& b.getClass().getSimpleName().endsWith("PersistenceAdapter"));
		}

		@Test
		void stubsFailWithUnsupportedOperation() {
			CategoryPersistencePort categories = context.getBean(CategoryPersistencePort.class);
			org.assertj.core.api.Assertions.assertThatThrownBy(categories::findAll)
					.isInstanceOf(UnsupportedOperationException.class);
		}

		@Test
		void categoryDomainBeansArePresent() {
			assertThat(context.getBeansOfType(CategoryCodeGenerator.class)).hasSize(1);
			assertThat(context.getBeansOfType(CategoryFactory.class)).hasSize(1);
		}

		@Test
		void categoryQueryPortIsAStubThatFails() {
			CategoryQueryPersistencePort query = context.getBean(CategoryQueryPersistencePort.class);
			DateRange range = new DateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
			assertThatThrownBy(() -> query.findWithActivity(range, null))
					.isInstanceOf(UnsupportedOperationException.class);
		}

		@Test
		void newNoDbStubsFailWithNoDbException() {
			CategoryPersistencePort categories = context.getBean(CategoryPersistencePort.class);
			TransactionPersistencePort transactions = context.getBean(TransactionPersistencePort.class);
			CategoryKey key = new CategoryKey(new CategoryCode("abc"), TransactionType.EXPENSE);
			Category category = new Category(key, "Salud", new HexColor("#112233"), 1);
			assertThatThrownBy(() -> categories.save(category)).isInstanceOf(UnsupportedOperationException.class)
					.hasMessageContaining("nodb");
			assertThatThrownBy(() -> categories.update(category)).isInstanceOf(UnsupportedOperationException.class)
					.hasMessageContaining("nodb");
			assertThatThrownBy(() -> categories.delete(key)).isInstanceOf(UnsupportedOperationException.class)
					.hasMessageContaining("nodb");
			assertThatThrownBy(() -> transactions.existsByCategory(key))
					.isInstanceOf(UnsupportedOperationException.class).hasMessageContaining("nodb");
			assertThatThrownBy(() -> transactions.deleteByCategory(key))
					.isInstanceOf(UnsupportedOperationException.class).hasMessageContaining("nodb");
		}

		@Test
		void transactionByIdStubsFailWithNoDbException() {
			TransactionPersistencePort transactions = context.getBean(TransactionPersistencePort.class);
			var id = com.myexpenses.monolith.domain.transaction.TransactionId.newId();
			assertThatThrownBy(() -> transactions.findById(id))
					.isInstanceOf(UnsupportedOperationException.class).hasMessageContaining("nodb");
			assertThatThrownBy(() -> transactions.update(null))
					.isInstanceOf(UnsupportedOperationException.class).hasMessageContaining("nodb");
			assertThatThrownBy(() -> transactions.delete(id))
					.isInstanceOf(UnsupportedOperationException.class).hasMessageContaining("nodb");
		}

		@Test
		void contextStartsWithoutTransactionManagerEvenThoughDeleteUseCaseIsTransactional() {
			assertThat(context.getBeansOfType(PlatformTransactionManager.class)).isEmpty();
			assertThat(context.getBean(DeleteCategoryUseCase.class)).isNotNull();
		}
	}

	@SpringBootTest(properties = "myexpenses.time-zone=Asia/Tokyo")
	@ActiveProfiles("nodb")
	@Nested
	class CustomTimeZone {

		@Autowired
		private Clock clock;

		@Test
		void timeZonePropertyChangesClockZone() {
			assertThat(clock.getZone()).isEqualTo(ZoneId.of("Asia/Tokyo"));
		}
	}
}
