package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;

/** Fixture de test: comprueba que el scan filtrado de bootstrap registra los @UseCase. */
@UseCase
public class WiringProbeUseCase {

	public String hello() {
		return "wired";
	}
}
