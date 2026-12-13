package com.myexpenses.monolith.infrastructure.rest.mapper;

import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.infrastructure.rest.dto.Period;
import com.myexpenses.monolith.infrastructure.rest.error.InvalidRequestException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import org.springframework.stereotype.Component;

/** Traduce los parametros de periodo del contrato al PeriodQuery del dominio (la validacion de reglas es del dominio). */
@Component
public class PeriodQueryMapper {

	public PeriodQuery toDomain(String yearMonth, LocalDate from, LocalDate to) {
		return new PeriodQuery(parseYearMonth(yearMonth), from, to);
	}

	public Period toDto(DateRange range) {
		return new Period(range.from(), range.to());
	}

	private YearMonth parseYearMonth(String yearMonth) {
		if (yearMonth == null) {
			return null;
		}
		try {
				return YearMonth.parse(yearMonth);
		} catch (DateTimeParseException e) {
			throw new InvalidRequestException("yearMonth", "must have format yyyy-MM");
		}
	}
}
