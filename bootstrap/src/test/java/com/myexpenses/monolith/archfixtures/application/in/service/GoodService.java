package com.myexpenses.monolith.archfixtures.application.in.service;

import com.myexpenses.monolith.application.common.stereotype.ApplicationService;

@ApplicationService
public class GoodService {
	private final Helper helper = new Helper();
	static class Helper { }
}
