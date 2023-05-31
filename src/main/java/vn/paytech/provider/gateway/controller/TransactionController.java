package vn.paytech.provider.gateway.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.common.URI;
import vn.paytech.provider.gateway.entity.Transaction;
import vn.paytech.provider.gateway.exception.RestException;
import vn.paytech.provider.gateway.io.TransactionCreateRequest;
import vn.paytech.provider.gateway.io.TransactionCreateResponse;

@RestController
@RequestMapping(URI.TRANSACTION_SERVICE + URI.API + URI.V1)
@Slf4j
public class TransactionController extends BaseController {
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/create", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity create(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestBody TransactionCreateRequest request
			) throws RestException, Exception {
		
		requestBody = mapper.writeValueAsString(request);
		log.info("TEST CREATE TXN REQUEST: {}", mapper.writeValueAsString(request));
		Transaction transactionCreated = transactionService.create(request);
		log.info("TEST CREATED TXN: {}", mapper.writeValueAsString(transactionCreated));
		
		return response(transactionCreated);
	}
}
