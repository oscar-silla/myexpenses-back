package com.myexpenses.monolith.application.common.pagination;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PageQueryTest {

	@Test
	void maxSizeIs100() {
		assertThat(PageQuery.MAX_SIZE).isEqualTo(100);
	}

	@Test
	void boundariesAreValid() {
		assertThat(new PageQuery(0, 1)).extracting(PageQuery::page, PageQuery::size).containsExactly(0, 1);
		assertThat(new PageQuery(5, 100)).extracting(PageQuery::page, PageQuery::size).containsExactly(5, 100);
	}

	@Test
	void negativePageIsRejected() {
		assertThatThrownBy(() -> new PageQuery(-1, 10)).isInstanceOf(IllegalArgumentException.class);
	}

	@ParameterizedTest
	@ValueSource(ints = { Integer.MIN_VALUE, -1, 0, 101, 1000 })
	void sizeOutOfRangeIsRejected(int size) {
		assertThatThrownBy(() -> new PageQuery(0, size)).isInstanceOf(IllegalArgumentException.class);
	}
}
