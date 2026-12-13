package com.myexpenses.monolith.bootstrap.config;

import com.myexpenses.monolith.application.common.pagination.PageQuery;
import com.myexpenses.monolith.application.common.pagination.PageResult;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.application.out.port.TransactionStatisticsPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.statistics.CategoryTotal;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Perfil {@code nodb}: sin PostgreSQL no hay adaptadores JPA (excluidos con {@code @Profile("!nodb")}),
 * asi que los puertos de salida se sustituyen por implementaciones que fallan al usarse.
 * El contexto arranca completo y los endpoints sin datos (ping) funcionan.
 */
@Slf4j
@Configuration
@Profile("nodb")
public class NoDatabaseConfig {

	private static UnsupportedOperationException noDb() {
		log.warn("Persistence port used with profile nodb");
		return new UnsupportedOperationException("Database not available (profile nodb)");
	}

	@Bean
	public CategoryPersistencePort categoryPersistencePort() {
		return new CategoryPersistencePort() {
			@Override
			public List<Category> findAll() {
				throw noDb();
			}
		};
	}

	@Bean
	public TransactionPersistencePort transactionPersistencePort() {
		return new TransactionPersistencePort() {
			@Override
			public Transaction save(Transaction transaction) {
				throw noDb();
			}

			@Override
			public PageResult<Transaction> findByPeriod(DateRange range, PageQuery pageQuery) {
				throw noDb();
			}

			@Override
			public PageResult<Transaction> findByPeriodAndType(DateRange range, TransactionType type,
					PageQuery pageQuery) {
				throw noDb();
			}
		};
	}

	@Bean
	public TransactionStatisticsPersistencePort transactionStatisticsPersistencePort() {
		return new TransactionStatisticsPersistencePort() {
			@Override
			public Map<TransactionType, Money> sumByType(DateRange range) {
				throw noDb();
			}

			@Override
			public List<CategoryTotal> sumByCategory(DateRange range, TransactionType type) {
				throw noDb();
			}
		};
	}
}
