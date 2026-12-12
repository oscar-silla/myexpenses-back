package com.myexpenses.monolith.archfixtures.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.archfixtures.application.in.port.OwnPort;
import com.myexpenses.monolith.archfixtures.application.in.service.GoodService;
import com.myexpenses.monolith.archfixtures.application.out.port.CleanRepositoryPort;

@UseCase
public class GoodUseCase implements OwnPort {
	private GoodService service;
	private CleanRepositoryPort repo;
	public void run() { }
}
