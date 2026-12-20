package com.myexpenses.monolith.infrastructure.rest.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.category.CategoryActivity;
import com.myexpenses.monolith.domain.exception.InvalidCategoryNameException;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.Fixtures;
import com.myexpenses.monolith.infrastructure.rest.dto.CreateCategoryCommand;
import com.myexpenses.monolith.infrastructure.rest.dto.UpdateCategoryCommand;
import com.myexpenses.monolith.infrastructure.rest.error.InvalidRequestException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CategoryRestMapperTest {

	private static final com.myexpenses.monolith.infrastructure.rest.dto.TransactionType EXPENSE =
			com.myexpenses.monolith.infrastructure.rest.dto.TransactionType.EXPENSE;

	private final CategoryRestMapper mapper = new CategoryRestMapper(new TransactionTypeMapper());

	@Test
	void toQueryKeepsPeriodAndType() {
		var query = mapper.toQuery(PeriodQuery.empty(), TransactionType.INCOME);
		assertThat(query.period()).isEqualTo(PeriodQuery.empty());
		assertThat(query.type()).isEqualTo(TransactionType.INCOME);
	}

	@Test
	void toQueryWithNullTypeMeansNoFilter() {
		assertThat(mapper.toQuery(PeriodQuery.empty(), null).type()).isNull();
	}

	@Test
	void toResponseMapsActivityFields() {
		var response = mapper.toResponse(List.of(
				new CategoryActivity(Fixtures.groceries(), 3, Money.eur(new BigDecimal("42.50")))));
		var item = response.getItems().get(0);
		assertThat(item.getCode()).isEqualTo("GROCERIES");
		assertThat(item.getName()).isEqualTo("Supermercado");
		assertThat(item.getType()).isEqualTo(EXPENSE);
		assertThat(item.getColor()).isEqualTo("#22C55E");
		assertThat(item.getTransactionCount()).isEqualTo(3);
		assertThat(item.getTotal()).isEqualByComparingTo("42.50");
		assertThat(item.getCurrency()).isEqualTo("EUR");
	}

	@Test
	void toResponseKeepsInputOrder() {
		var response = mapper.toResponse(List.of(
				new CategoryActivity(Fixtures.salary(), 0, Money.eur(BigDecimal.ZERO)),
				new CategoryActivity(Fixtures.rent(), 0, Money.eur(BigDecimal.ZERO))));
		assertThat(response.getItems()).extracting(i -> i.getCode()).containsExactly("SALARY", "RENT");
	}

	@Test
	void toDtoAndToRefMapCategory() {
		var dto = mapper.toDto(Fixtures.rent());
		assertThat(dto.getCode()).isEqualTo("RENT");
		assertThat(dto.getName()).isEqualTo("Alquiler");
		assertThat(dto.getColor()).isEqualTo("#EF4444");
		assertThat(dto.getType()).isEqualTo(EXPENSE);
		var ref = mapper.toRef(Fixtures.rent());
		assertThat(ref.getCode()).isEqualTo("RENT");
		assertThat(ref.getName()).isEqualTo("Alquiler");
		assertThat(ref.getColor()).isEqualTo("#EF4444");
	}

	@Test
	void toCreateCommandTrimsNameAndMapsType() {
		var cmd = mapper.toCommand(new CreateCategoryCommand("  Salud ", EXPENSE, "#AA00FF"));
		assertThat(cmd.type()).isEqualTo(TransactionType.EXPENSE);
		assertThat(cmd.name().value()).isEqualTo("Salud");
		assertThat(cmd.color().value()).isEqualTo("#AA00FF");
	}

	@Test
	void toCreateCommandWithBlankNameThrowsDomainException() {
		assertThatThrownBy(() -> mapper.toCommand(new CreateCategoryCommand("   ", EXPENSE, "#AA00FF")))
				.isInstanceOf(InvalidCategoryNameException.class);
	}

	@Test
	void toUpdateCommandWithBothFields() {
		var request = new UpdateCategoryCommand().name("Nuevo").color("#112233");
		var cmd = mapper.toCommand(EXPENSE, "ABC", request);
		assertThat(cmd.key().code().value()).isEqualTo("ABC");
		assertThat(cmd.key().type()).isEqualTo(TransactionType.EXPENSE);
		assertThat(cmd.name().value()).isEqualTo("Nuevo");
		assertThat(cmd.color().value()).isEqualTo("#112233");
	}

	@Test
	void toUpdateCommandWithOnlyNameOrOnlyColor() {
		var onlyName = mapper.toCommand(EXPENSE, "ABC", new UpdateCategoryCommand().name("Nuevo"));
		assertThat(onlyName.name()).isNotNull();
		assertThat(onlyName.color()).isNull();
		var onlyColor = mapper.toCommand(EXPENSE, "ABC", new UpdateCategoryCommand().color("#112233"));
		assertThat(onlyColor.name()).isNull();
		assertThat(onlyColor.color()).isNotNull();
	}

	@Test
	void toUpdateCommandWithEmptyBodyThrowsInvalidRequest() {
		assertThatThrownBy(() -> mapper.toCommand(EXPENSE, "ABC", new UpdateCategoryCommand()))
				.isInstanceOfSatisfying(InvalidRequestException.class,
						e -> assertThat(e.getField()).isEqualTo("body"));
	}

	@Test
	void toKeyMapsCodeAndType() {
		var key = mapper.toKey(EXPENSE, "XYZ");
		assertThat(key.code().value()).isEqualTo("XYZ");
		assertThat(key.type()).isEqualTo(TransactionType.EXPENSE);
	}

	@Test
	void toKeyWithNullTypeThrowsInvalidRequest() {
		assertThatThrownBy(() -> mapper.toKey(null, "XYZ")).isInstanceOf(InvalidRequestException.class);
	}
}
