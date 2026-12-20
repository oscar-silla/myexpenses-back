package com.myexpenses.monolith.archfixtures.application.in.service;

import com.myexpenses.monolith.application.common.stereotype.ApplicationService;
import org.springframework.transaction.annotation.Transactional;

@ApplicationService
public class TransactionalService {
	@Transactional
	public void run() { }
}
