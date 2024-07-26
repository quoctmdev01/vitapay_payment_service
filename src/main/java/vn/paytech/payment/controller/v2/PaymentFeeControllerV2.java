package vn.paytech.payment.controller.v2;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.URI;
import vn.paytech.payment.controller.BaseController;
import vn.paytech.payment.io.fee.MerchantCalculatePaymentFeeRequest;
import vn.paytech.payment.service.facade.fee.PaymentFeeFacade;
import vn.paytech.payment.utils.AssertUtil;

@RestController
@RequestMapping(value = URI.PAYMENT_SERVICE + URI.API + URI.V2 + "/fee")
public class PaymentFeeControllerV2 extends BaseController {

	private static final Logger logger = LoggerFactory.getLogger(PaymentFeeControllerV2.class);

	@Autowired
	protected PaymentFeeFacade paymentFeeFacade;

	@Autowired
	protected CoreChannelFactory coreChannelFactory;
	
	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/calculate", produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<?> authorize(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "signature", required = true) String signature,
			@RequestBody @Validated String requestBody) throws Exception {
		logger.info("[{}][{}][FeeCalculateRequest] Request : {}", traceId, channel, requestBody);
		MerchantCalculatePaymentFeeRequest requestData = validateRequest(requestBody, MerchantCalculatePaymentFeeRequest.class);
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(channel);
		AssertUtil.isTrue(
				coreChannel.getAuthenticator().isVerifyRequest(requestBody, signature), 
				CommonCode.SIGN_INVALID,
				"Chữ ký không hợp lệ"
		);
		return response(paymentFeeFacade.calculateFee(requestData, channel));
	}
	// @formatter:on

}
