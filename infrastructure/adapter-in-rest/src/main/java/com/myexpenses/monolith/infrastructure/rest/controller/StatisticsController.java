package com.myexpenses.monolith.infrastructure.rest.controller;

import com.myexpenses.monolith.application.in.port.GetCategoryBreakdownInputPort;
import com.myexpenses.monolith.application.in.port.GetPeriodSummaryInputPort;
import com.myexpenses.monolith.infrastructure.rest.api.StatisticsApi;
import com.myexpenses.monolith.infrastructure.rest.dto.CategoryBreakdownResponse;
import com.myexpenses.monolith.infrastructure.rest.dto.PeriodSummaryResponse;
import com.myexpenses.monolith.infrastructure.rest.dto.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.mapper.PeriodQueryMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.StatisticsRestMapper;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class StatisticsController implements StatisticsApi {

	private final GetPeriodSummaryInputPort getPeriodSummary;
	private final GetCategoryBreakdownInputPort getCategoryBreakdown;
	private final PeriodQueryMapper periodMapper;
	private final StatisticsRestMapper mapper;

	@Override
	public ResponseEntity<PeriodSummaryResponse> getPeriodSummary(String yearMonth, LocalDate from, LocalDate to) {
		log.info("Getting period summary yearMonth={} from={} to={}", yearMonth, from, to);
		var summary = getPeriodSummary.getSummary(periodMapper.toDomain(yearMonth, from, to));
		return ResponseEntity.ok(mapper.toResponse(summary));
	}

	@Override
	public ResponseEntity<CategoryBreakdownResponse> getCategoryBreakdown(String yearMonth, LocalDate from,
			LocalDate to, TransactionType type) {
		log.info("Getting category breakdown yearMonth={} from={} to={} type={}", yearMonth, from, to, type);
		var result = getCategoryBreakdown.getBreakdown(mapper.toBreakdownQuery(yearMonth, from, to, type));
		return ResponseEntity.ok(mapper.toResponse(result));
	}
}
