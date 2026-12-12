package com.myexpenses.monolith.archfixtures.application.in.service;

import com.myexpenses.monolith.application.common.stereotype.ApplicationService;
import com.myexpenses.monolith.archfixtures.application.in.usecase.OtherUseCase;

@ApplicationService
public class BadServiceCallsUseCase {
	private OtherUseCase useCase;
}
