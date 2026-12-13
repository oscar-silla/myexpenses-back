package com.myexpenses.monolith.application.common.pagination;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PageResultTest {

	@Test
	void itemsAreDefensivelyCopiedAndImmutable() {
		List<String> source = new ArrayList<>(List.of("a", "b"));
		PageResult<String> result = new PageResult<>(source, 0, 10, 2);
		source.add("c");
		assertThat(result.items()).containsExactly("a", "b");
		assertThatThrownBy(() -> result.items().add("x")).isInstanceOf(UnsupportedOperationException.class);
	}

	@Test
	void totalPagesWithNoElementsIsZero() {
		assertThat(new PageResult<>(List.of(), 0, 10, 0).totalPages()).isZero();
	}

	@Test
	void totalPagesExactMultiple() {
		assertThat(new PageResult<>(List.of(), 0, 10, 30).totalPages()).isEqualTo(3);
	}

	@Test
	void totalPagesWithRemainder() {
		assertThat(new PageResult<>(List.of(), 0, 10, 31).totalPages()).isEqualTo(4);
	}

	@Test
	void totalPagesWithSizeOne() {
		assertThat(new PageResult<>(List.of(), 0, 1, 7).totalPages()).isEqualTo(7);
	}

	@Test
	void mapTransformsItemsKeepingMetadata() {
		PageResult<Integer> mapped = new PageResult<>(List.of("a", "bb"), 2, 5, 12).map(String::length);
		assertThat(mapped.items()).containsExactly(1, 2);
		assertThat(mapped.page()).isEqualTo(2);
		assertThat(mapped.size()).isEqualTo(5);
		assertThat(mapped.totalElements()).isEqualTo(12);
	}
}
