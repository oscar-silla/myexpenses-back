package com.myexpenses.monolith.infrastructure.rest.mapper;

import com.myexpenses.monolith.application.in.model.CategoryBreakdownQuery;
import com.myexpenses.monolith.application.in.model.CategoryBreakdownResult;
import com.myexpenses.monolith.domain.statistics.CategoryBreakdown;
import com.myexpenses.monolith.domain.statistics.CategoryShare;
import com.myexpenses.monolith.domain.statistics.PeriodSummary;
import com.myexpenses.monolith.infrastructure.rest.dto.CategoryBreakdownGroup;
import com.myexpenses.monolith.infrastructure.rest.dto.CategoryBreakdownItem;
import com.myexpenses.monolith.infrastructure.rest.dto.CategoryBreakdownResponse;
import com.myexpenses.monolith.infrastructure.rest.dto.PeriodSummaryResponse;
import java.math.RoundingMode;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StatisticsRestMapper {

	private static final int PERCENTAGE_SCALE = 1;

	private final TransactionTypeMapper typeMapper;
	private final PeriodQueryMapper periodMapper;

	public CategoryBreakdownQuery toBreakdownQuery(String yearMonth, LocalDate from, LocalDate to,
			com.myexpenses.monolith.infrastructure.rest.dto.TransactionType type) {
		return new CategoryBreakdownQuery(periodMapper.toDomain(yearMonth, from, to),
				typeMapper.toDomainOptional(type));
	}

	public PeriodSummaryResponse toResponse(PeriodSummary summary) {
		return new PeriodSummaryResponse(
				periodMapper.toDto(summary.range()),
				summary.balance().currency().getCurrencyCode(),
				summary.totalIncome().amount(),
				summary.totalExpense().amount(),
				summary.balance().amount());
	}

	public CategoryBreakdownResponse toResponse(CategoryBreakdownResult result) {
		return new CategoryBreakdownResponse(
				periodMapper.toDto(result.range()),
				"EUR",
				result.breakdowns().stream().map(this::toGroup).toList());
	}

	private CategoryBreakdownGroup toGroup(CategoryBreakdown breakdown) {
		return new CategoryBreakdownGroup(
				typeMapper.toDto(breakdown.type()),
				breakdown.total().amount(),
				breakdown.shares().stream().map(this::toItem).toList());
	}

	private CategoryBreakdownItem toItem(CategoryShare share) {
		return new CategoryBreakdownItem(
				share.category().key().code().value(),
				share.category().name(),
				share.category().color().value(),
				share.amount().amount(),
				share.percentage().setScale(PERCENTAGE_SCALE, RoundingMode.HALF_EVEN));
	}
}
