package com.myexpenses.monolith.archfixtures.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.archfixtures.application.in.port.ForeignPort;
import com.myexpenses.monolith.archfixtures.application.in.port.OwnPort;

@UseCase
public class BadUseCaseUsesForeignPort implements OwnPort {
	private ForeignPort foreign;
	public void run() { }
}
