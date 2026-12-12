package com.myexpenses.monolith.infrastructure.rest.controller;

import com.myexpenses.monolith.infrastructure.rest.api.PingApi;
import com.myexpenses.monolith.infrastructure.rest.dto.PingResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
public class PingController implements PingApi {

	@Override
	public ResponseEntity<PingResponse> ping() {
		log.debug("Ping requested");
		return ResponseEntity.ok(new PingResponse(PingResponse.StatusEnum.UP));
	}
}
