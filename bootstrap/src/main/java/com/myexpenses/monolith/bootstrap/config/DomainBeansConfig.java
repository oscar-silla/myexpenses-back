package com.myexpenses.monolith.bootstrap.config;

import com.myexpenses.monolith.domain.category.CategoryCodeGenerator;
import com.myexpenses.monolith.domain.category.CategoryFactory;
import com.myexpenses.monolith.domain.category.RandomUuidCategoryCodeGenerator;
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


@Slf4j
@Configuration
public class DomainBeansConfig {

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
	public CategoryCodeGenerator categoryCodeGenerator() {
		return new RandomUuidCategoryCodeGenerator();
	}

	@Bean
	public CategoryFactory categoryFactory(CategoryCodeGenerator categoryCodeGenerator) {
		return new CategoryFactory(categoryCodeGenerator);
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
