package vn.paytech.payment.controller.ipn;

import javax.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import vn.paytech.payment.common.URI;
import vn.paytech.payment.controller.BaseController;
import vn.paytech.payment.core.PaymentProcessManager;
import vn.paytech.payment.core.handler.card.international.fptpay.FptPayInternationalCardPaymentMethodHandler;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.ipn.FptPayIpnRequest;
import vn.paytech.payment.core.handler.card.international.fptpay.connect.io.redirect.FptPayCallbackRequest;
import vn.paytech.payment.core.payment_option.PaymentOption;

@CrossOrigin
@RestController
@RequestMapping(URI.PAYMENT_SERVICE + URI.API + URI.V1 + URI.FPT_PAY)
public class FptPayController extends BaseController {

	@Autowired
	protected PaymentProcessManager paymentProcessManager;

	@Autowired
	protected FptPayInternationalCardPaymentMethodHandler fptPaymentMethodHandler;

	// @formatter:off
	@CrossOrigin(origins = "*")
	@GetMapping(value = "/payment/callback")
	@ResponseBody
	public ResponseEntity<?> callback(
			@RequestParam(name = "merchant_id", required = false) String merchantId,
			@RequestParam(name = "terminal_id", required = false) String terminalId,
			@RequestParam(name = "order_id", required = false) String orderId,
			@RequestParam(name = "order_status", required = false) String orderStatus,
			@RequestParam(name = "txn_code", required = false) String txnCode,
			@RequestParam(name = "txn_amount", required = false) String txnAmount,
			@RequestParam(name = "txn_fee", required = false) String txnFee,
			@RequestParam(name = "txn_discount", required = false) String txnDiscount,
			@RequestParam(name = "txn_currency", required = false) String txnCurrency,
			@RequestParam(name = "payment_method", required = false) String paymentMethod,
			@RequestParam(name = "payment_card_brand", required = false) String paymentCardBrand,
			@RequestParam(name = "payment_card_bin", required = false) String paymentCardBin,
			@RequestParam(name = "payment_card_suffix", required = false) String paymentCardSuffix,
			@RequestParam(name = "result_code", required = false) String resultCode,
			@RequestParam(name = "result_explicit_code", required = false) String resultExplicitCode,
			@RequestParam(name = "signature", required = false) String signature) throws Exception {
		FptPayCallbackRequest requestData = FptPayCallbackRequest.builder()
			.merchantId(merchantId)
			.terminalId(terminalId)
			.orderId(orderId)
			.orderStatus(orderStatus)
			.txnCode(txnCode)
			.txnAmount(txnAmount)
			.txnFee(txnFee)
			.txnDiscount(txnDiscount)
			.txnCurrency(txnCurrency)
			.paymentMethod(paymentMethod)
			.paymentCardBrand(paymentCardBrand)
			.paymentCardBin(paymentCardBin)
			.paymentCardSuffix(paymentCardSuffix)
			.resultCode(resultCode)
			.resultExplicitCode(resultExplicitCode)
			.signature(signature)
			.build();
		return ResponseEntity.status(HttpStatus.FOUND)
				.location(new java.net.URI(paymentProcessManager.result(orderId, () -> fptPaymentMethodHandler.result(requestData), PaymentOption.builder().build())))
				.build();
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/payment/ipn")
	@ResponseBody
	public ResponseEntity<?> ipn(@Valid @RequestBody FptPayIpnRequest requestData) throws Exception {
		paymentProcessManager.handle(requestData.getOrder().getId(), () -> fptPaymentMethodHandler.approve(requestData), PaymentOption.builder().build());
		return ResponseEntity.noContent().build();
	}
	// @formatter:on

}
