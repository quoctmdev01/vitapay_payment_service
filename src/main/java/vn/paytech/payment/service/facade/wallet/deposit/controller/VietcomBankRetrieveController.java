package vn.paytech.payment.service.facade.wallet.deposit.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb.io.VcbIpnRequest;

@RestController
@RequestMapping(value = "/payment-service/api/v1/ipn/vcb")
@RequiredArgsConstructor
public class VietcomBankRetrieveController {

	private static final Logger logger = LoggerFactory.getLogger(VietcomBankRetrieveController.class);
	
	private final ObjectMapper mapper;

	@PostMapping
	@SneakyThrows
	protected ResponseEntity<?> ipn(@RequestBody VcbIpnRequest request) {
		logger.info("VCB IPN : {}", mapper.writeValueAsString(request));
		return ResponseEntity.noContent().build();
	}

}
