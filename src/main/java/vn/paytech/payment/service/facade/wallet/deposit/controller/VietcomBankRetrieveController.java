package vn.paytech.payment.service.facade.wallet.deposit.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb.VietcombankDepositAdapter;
import vn.paytech.payment.service.facade.wallet.deposit.adapter.vcb.io.VcbIpnRequest;

@RestController
@RequestMapping(value = "/payment-service/api/v1/ipn/vcb")
@RequiredArgsConstructor
public class VietcomBankRetrieveController {

	protected final VietcombankDepositAdapter vietcombankDepositAdapter;

	@PostMapping
	protected ResponseEntity<?> ipn(@RequestBody VcbIpnRequest request) {
		return ResponseEntity.ok(vietcombankDepositAdapter.apply(request));
	}

}
