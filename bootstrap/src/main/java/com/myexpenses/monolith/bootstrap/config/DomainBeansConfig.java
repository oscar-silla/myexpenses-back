package com.myexpenses.monolith.bootstrap.config;

import com.myexpenses.monolith.domain.period.DateRangeFactory;
import com.myexpenses.monolith.domain.statistics.LargestRemainderPercentageAllocator;
import com.myexpenses.monolith.domain.statistics.PercentageAllocator;
import com.myexpenses.monolith.domain.transaction.TransactionFactory;
import java.time.Clock;
import java.time.ZoneId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Beans de objetos de dominio (puros, sin anotaciones de Spring) y del {@link Clock} de negocio.
 */
@Slf4j
@Configuration
public class DomainBeansConfig {

	/** Unica fuente de "hoy" para el negocio: zona fija (Europe/Madrid por defecto). */
	@Bean
	public Clock clock(@Value("${myexpenses.time-zone:Europe/Madrid}") String timeZone) {
		ZoneId zone = ZoneId.of(timeZone);
		log.info("Business clock zone={}", zone);
		return Clock.system(zone);
	}

	@Bean
	public TransactionFactory transactionFactory(Clock clock) {
		return new TransactionFactory(clock);
	}

	@Bean
	public DateRangeFactory dateRangeFactory(Clock clock) {
		return DateRangeFactory.withDefaults(clock);
	}

	@Bean
	public PercentageAllocator percentageAllocator() {
		return new LargestRemainderPercentageAllocator();
	}
}
