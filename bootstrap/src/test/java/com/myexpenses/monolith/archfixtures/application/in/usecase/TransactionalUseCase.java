package com.myexpenses.monolith.archfixtures.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import org.springframework.transaction.annotation.Transactional;

@UseCase
public class TransactionalUseCase {
	@Transactional
	public void run() { }
}
