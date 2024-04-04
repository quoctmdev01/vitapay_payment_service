package vn.paytech.payment.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.payment.channel.CoreChannel;
import vn.paytech.payment.channel.CoreChannelFactory;
import vn.paytech.payment.common.JCode.CommonCode;
import vn.paytech.payment.common.URI;
import vn.paytech.payment.service.facade.refund.RefundFacade;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequest;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequestValidationDefiner.ExecuteRefundRequestValidationDefiner;
import vn.paytech.payment.service.facade.refund.valueobj.RefundRequestValidationDefiner.RetrieveRefundRequestValidationDefiner;
import vn.paytech.payment.utils.AssertUtil;

@RestController
@RequestMapping(URI.PAYMENT_SERVICE + URI.API + URI.V1 + URI.REFUND)
@Slf4j
public class RefundController extends BaseController {

	@Autowired
	private RefundFacade refundFacade;

	@Autowired
	private CoreChannelFactory coreChannelFactory;

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<?> requestRefundTransaction(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "signature", required = true) String signature,
			@RequestBody @Validated String requestBody) throws Exception {
		log.info("[{}][{}][RefundRequest] Create Request : {}", traceId, channel, requestBody);
		RefundRequest refundRequest = validateRequest(requestBody, RefundRequest.class);
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(channel);
		AssertUtil.isTrue(
				coreChannel.getAuthenticator().isVerifyRequest(requestBody, signature), 
				CommonCode.SIGN_INVALID,
				"Chữ ký không hợp lệ"
		);
		return response(CommonCode.OK, refundFacade.requestRefundTransaction(refundRequest, coreChannel));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PutMapping(value = "/confirm")
	public ResponseEntity<?> confirmRefundTransaction(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "signature", required = true) String signature,
			@RequestBody @Validated String requestBody) throws Exception {
		log.info("[{}][{}][RefundRequest] Confirm Request : {}", traceId, channel, requestBody);
		RefundRequest refundRequest = validateRequest(requestBody, RefundRequest.class);
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(channel);
		AssertUtil.isTrue(
				coreChannel.getAuthenticator().isVerifyRequest(requestBody, signature), 
				CommonCode.SIGN_INVALID,
				"Chữ ký không hợp lệ"
		);
		return response(CommonCode.OK, refundFacade.confirmRefundTransaction(refundRequest, coreChannel));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PutMapping(value = "/approve")
	public ResponseEntity<?> approveRefundTransaction(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "signature", required = true) String signature,
			@RequestBody @Validated String requestBody) throws Exception {
		log.info("[{}][{}][RefundRequest] Approve Request : {}", traceId, channel, traceId, channel, requestBody);
		RefundRequest refundRequest = validateRequest(requestBody, RefundRequest.class);
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(channel);
		AssertUtil.isTrue(
				coreChannel.getAuthenticator().isVerifyRequest(requestBody, signature), 
				CommonCode.SIGN_INVALID,
				"Chữ ký không hợp lệ"
		);
		return response(CommonCode.OK, refundFacade.approveRefundTransaction(refundRequest, coreChannel));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PutMapping(value = "/reject")
	public ResponseEntity<?> rejectRefundTransaction(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "signature", required = true) String signature,
			@RequestBody @Validated String requestBody) throws Exception {
		log.info("[{}][{}][RefundRequest] Reject Request : {}", traceId, channel, requestBody);
		RefundRequest refundRequest = validateRequest(requestBody, RefundRequest.class);
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(channel);
		AssertUtil.isTrue(
				coreChannel.getAuthenticator().isVerifyRequest(requestBody, signature), 
				CommonCode.SIGN_INVALID,
				"Chữ ký không hợp lệ"
		);
		return response(CommonCode.OK, refundFacade.rejectRefundTransaction(refundRequest, coreChannel));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/execute")
	public ResponseEntity<?> executeRefundTransaction(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "signature", required = true) String signature,
			@RequestBody @Validated String requestBody) throws Exception {
		log.info("[{}][{}][RefundRequest] Execute Request : {}", traceId, channel, requestBody);
		RefundRequest refundRequest = validateRequest(requestBody, RefundRequest.class, ExecuteRefundRequestValidationDefiner.class);
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(channel);
		AssertUtil.isTrue(
				coreChannel.getAuthenticator().isVerifyRequest(requestBody, signature), 
				CommonCode.SIGN_INVALID,
				"Chữ ký không hợp lệ"
		);
		return response(CommonCode.OK, refundFacade.executeRefundTransaction(refundRequest, coreChannel));
	}
	// @formatter:on

	// @formatter:off
	@CrossOrigin(origins = "*")
	@PostMapping(value = "/retrieve")
	public ResponseEntity<?> retrieveRefundTransaction(
			@RequestHeader(name = "traceId", required = true) String traceId,
			@RequestHeader(name = "channel", required = true) String channel,
			@RequestHeader(name = "signature", required = true) String signature,
			@RequestBody @Validated String requestBody) throws Exception {
		log.info("[{}][{}][RefundRequest] Retrieve Request : {}", traceId, channel, requestBody);
		RefundRequest refundRequest = validateRequest(requestBody, RefundRequest.class, RetrieveRefundRequestValidationDefiner.class);
		CoreChannel coreChannel = coreChannelFactory.createCoreChannel(channel);
		AssertUtil.isTrue(
				coreChannel.getAuthenticator().isVerifyRequest(requestBody, signature), 
				CommonCode.SIGN_INVALID,
				"Chữ ký không hợp lệ"
		);
		return response(CommonCode.OK, refundFacade.retrieveRefundTransaction(refundRequest, coreChannel));
	}
	// @formatter:on

}
