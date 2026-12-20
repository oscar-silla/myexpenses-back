package com.myexpenses.monolith.archfixtures.application.in.model;

import org.springframework.transaction.annotation.Transactional;

public class TransactionalAnnotationUser {
	@Transactional
	public void run() { }
}
