package vn.paytech.payment.controller.v3;

import java.util.Optional;

import javax.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import vn.paytech.payment.common.URI;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.controller.BaseController;
import vn.paytech.payment.core.PaymentProcessManager;
import vn.paytech.payment.core.payment_option.PaymentOption;
import vn.paytech.payment.io.attempt.PaymentAttemptRequest;
import vn.paytech.payment.io.attempt.PaymentAttemptResponse;

@RestController
@RequestMapping(URI.PAYMENT_SERVICE + URI.API + URI.V3)
@RequiredArgsConstructor
public class PaymentControllerV3 extends BaseController {

	protected final PaymentProcessManager paymentProcessManager;

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/payment_intents/{id}/confirm")
	@ResponseBody
	public ResponseEntity<?> confirm(
			@RequestHeader(name = "orderKey", required = false) String orderKey,
			@PathVariable(name = "id") String id,
			@RequestBody @Valid PaymentAttemptRequest attemptRequest) throws Exception {
		PaymentAttemptResponse response = paymentProcessManager.attempt(id, orderKey, attemptRequest.getPaymentMethod(), Optional.ofNullable(attemptRequest.getPaymentOption()).orElseGet(() -> PaymentOption.builder().build()));
		return response(CommonCode.OK, response);
	}
	// @formatter:on

}
