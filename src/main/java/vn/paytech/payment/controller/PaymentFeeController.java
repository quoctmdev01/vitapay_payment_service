package vn.paytech.payment.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import vn.paytech.payment.common.URI;
import vn.paytech.payment.io.fee.CalculatePaymentFeeRequest;
import vn.paytech.payment.service.facade.fee.PaymentFeeFacade;

@RestController
@RequestMapping(value = URI.PAYMENT_SERVICE + URI.API + URI.V1 + "/fee")
public class PaymentFeeController extends BaseController {

	@Autowired
	protected PaymentFeeFacade paymentFeeFacade;

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/calculate", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<?> authorize(@RequestHeader(name = "orderKey") String orderKey, @RequestBody CalculatePaymentFeeRequest request) throws Exception {
		super.validateRequest(request);
		request.setOrderKey(orderKey);
		return response(paymentFeeFacade.calculatePaymentFee(request));
	}
	// @formatter:on

}
