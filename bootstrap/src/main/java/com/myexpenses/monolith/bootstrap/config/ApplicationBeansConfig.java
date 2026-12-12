package com.myexpenses.monolith.bootstrap.config;

import com.myexpenses.monolith.application.common.stereotype.ApplicationService;
import com.myexpenses.monolith.application.common.stereotype.UseCase;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

/**
 * Registra como beans las clases de application anotadas con los estereotipos propios.
 */
@Configuration
@ComponentScan(
		basePackages = "com.myexpenses.monolith.application",
		useDefaultFilters = false,
		includeFilters = @ComponentScan.Filter(type = FilterType.ANNOTATION,
				classes = {UseCase.class, ApplicationService.class}))
public class ApplicationBeansConfig {
}
