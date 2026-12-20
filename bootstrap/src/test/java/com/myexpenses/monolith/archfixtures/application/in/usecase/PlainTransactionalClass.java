package com.myexpenses.monolith.archfixtures.application.in.usecase;

import org.springframework.transaction.annotation.Transactional;

@Transactional
public class PlainTransactionalClass {
	public void run() { }
}
