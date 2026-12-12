package com.myexpenses.monolith.archfixtures.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;

@UseCase
public class BadUseCaseCallsUseCase {
	private OtherUseCase other;
}
