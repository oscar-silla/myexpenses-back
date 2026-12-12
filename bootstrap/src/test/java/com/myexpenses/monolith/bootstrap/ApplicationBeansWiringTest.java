package com.myexpenses.monolith.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.usecase.WiringProbeUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("nodb")
class ApplicationBeansWiringTest {

	@Autowired
	private ApplicationContext context;

	@Test
	void useCaseAnnotatedClassIsRegisteredAsBean() {
		assertThat(context.getBeansOfType(WiringProbeUseCase.class)).hasSize(1);
		assertThat(context.getBean(WiringProbeUseCase.class).hello()).isEqualTo("wired");
		assertThat(context.getBeansWithAnnotation(UseCase.class)).containsValue(context.getBean(WiringProbeUseCase.class));
	}
}
