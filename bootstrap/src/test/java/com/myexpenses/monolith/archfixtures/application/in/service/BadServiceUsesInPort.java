package com.myexpenses.monolith.archfixtures.application.in.service;

import com.myexpenses.monolith.application.common.stereotype.ApplicationService;
import com.myexpenses.monolith.archfixtures.application.in.port.OwnPort;

@ApplicationService
public class BadServiceUsesInPort {
	private OwnPort port;
}
